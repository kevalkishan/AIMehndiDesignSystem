package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.model.OwnerType;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.net.URI;
import java.util.Base64;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.s3.enabled", havingValue = "true")
public class S3ImageStorageService implements ImageStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3ImageStorageService.class);

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final RestClient restClient;
    private final String bucketName;
    private final String keyPrefix;
    private final Duration urlExpiry;

    public S3ImageStorageService(
            S3Client s3Client,
            S3Presigner s3Presigner,
            @Value("${app.storage.s3.bucket:}") String bucketName,
            @Value("${app.storage.s3.key-prefix:images}") String keyPrefix,
            @Value("${app.storage.s3.url-expiry-minutes:1440}") long urlExpiryMinutes
    ) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.restClient = RestClient.builder().build();
        this.bucketName = bucketName == null ? "" : bucketName.trim();
        this.keyPrefix = normalizeKeyPrefix(keyPrefix);
        this.urlExpiry = Duration.ofMinutes(Math.max(1, urlExpiryMinutes));
    }

    @PostConstruct
    void validateConfiguration() {
        if (bucketName.isBlank()) {
            throw new IllegalStateException("app.storage.s3.bucket must be configured when app.storage.s3.enabled=true");
        }
    }

    @Override
    public String storeGeneratedImage(String sourceImageUrl, OwnerType ownerType, Long userId, String guestToken) {
        if (sourceImageUrl == null || sourceImageUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Generated image URL was empty");
        }

        DownloadedImage downloadedImage = downloadImage(sourceImageUrl);
        String objectKey = buildObjectKey(ownerType, userId, guestToken, downloadedImage.fileExtension());

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType(downloadedImage.contentType())
                    .build();
            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(downloadedImage.content()));
            log.info("Stored generated image in S3 bucket={} key={}", bucketName, objectKey);
            return objectKey;
        } catch (S3Exception ex) {
            log.error("Failed to upload generated image to S3 bucket={} sourceUrl={}", bucketName, sourceImageUrl);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to upload generated image to storage", ex);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Unexpected image storage failure sourceUrl={}", sourceImageUrl, ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to store generated image", ex);
        }
    }

    private DownloadedImage downloadImage(String sourceImageUrl) {
        if (sourceImageUrl.regionMatches(true, 0, "data:", 0, 5)) {
            return decodeDataUrl(sourceImageUrl);
        }
        return downloadFromUrl(sourceImageUrl);
    }

    private DownloadedImage decodeDataUrl(String sourceImageUrl) {
        int commaIndex = sourceImageUrl.indexOf(',');
        if (commaIndex < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Generated image data URL is malformed");
        }

        String metadata = sourceImageUrl.substring(5, commaIndex);
        String payload = sourceImageUrl.substring(commaIndex + 1);
        boolean isBase64 = metadata.toLowerCase(Locale.ROOT).contains(";base64");
        if (!isBase64) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Generated image data URL is not base64 encoded");
        }

        String contentType = metadata.split(";", 2)[0].trim();
        if (contentType.isBlank()) {
            contentType = "image/png";
        }

        try {
            byte[] content = Base64.getDecoder().decode(payload);
            if (content.length == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Generated image data URL returned empty content");
            }
            String fileExtension = resolveFileExtension(contentType, sourceImageUrl);
            return new DownloadedImage(content, contentType, fileExtension);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Generated image data URL has invalid base64 payload", ex);
        }
    }

    private DownloadedImage downloadFromUrl(String sourceImageUrl) {
        try {
            URI sourceUri = URI.create(sourceImageUrl);
            ResponseEntity<byte[]> response = restClient.get()
                    .uri(sourceUri)
                    .retrieve()
                    .toEntity(byte[].class);
            byte[] content = response.getBody();
            if (content == null || content.length == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Generated image download returned empty content");
            }

            String contentType = detectContentType(response.getHeaders().getContentType(), sourceImageUrl);
            String fileExtension = resolveFileExtension(contentType, sourceImageUrl);
            return new DownloadedImage(content, contentType, fileExtension);
        } catch (RestClientResponseException ex) {
            String body = ex.getResponseBodyAsString();
            if (body != null && body.length() > 200) {
                body = body.substring(0, 200) + "...";
            }
            log.warn("Failed to download generated image status={} sourceUrl={} responseBody={}",
                    ex.getStatusCode().value(), truncateForLog(sourceImageUrl), body);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to download generated image", ex);
        }
    }

    @Override
    public String resolveImageUrl(String storedImageReference) {
        if (storedImageReference == null || storedImageReference.isBlank()) {
            return storedImageReference;
        }
        if (storedImageReference.startsWith("http://") || storedImageReference.startsWith("https://")) {
            return storedImageReference;
        }

        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(storedImageReference)
                    .build();
            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(urlExpiry)
                    .getObjectRequest(getObjectRequest)
                    .build();
            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (Exception ex) {
            log.error("Failed to create access URL for bucket={} key={}", bucketName, storedImageReference, ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to prepare stored image URL", ex);
        }
    }

    private String buildObjectKey(OwnerType ownerType, Long userId, String guestToken, String extension) {
        LocalDate now = LocalDate.now();
        String ownerFolder = switch (ownerType) {
            case USER, ADMIN -> "user-" + normalizeOwnerSegment(userId == null ? "unknown" : userId.toString());
            case GUEST -> "guest-" + normalizeOwnerSegment(guestToken == null ? "unknown" : guestToken);
        };

        return keyPrefix
                + "/"
                + ownerType.name().toLowerCase(Locale.ROOT)
                + "/"
                + now.getYear()
                + "/"
                + String.format("%02d", now.getMonthValue())
                + "/"
                + ownerFolder
                + "-"
                + UUID.randomUUID()
                + extension;
    }

    private String normalizeOwnerSegment(String value) {
        String normalized = value.replaceAll("[^a-zA-Z0-9-_]", "-");
        return normalized.length() > 40 ? normalized.substring(0, 40) : normalized;
    }

    private String detectContentType(MediaType mediaType, String sourceImageUrl) {
        if (mediaType != null) {
            return mediaType.toString();
        }
        String lower = sourceImageUrl.toLowerCase(Locale.ROOT);
        if (lower.contains(".jpg") || lower.contains(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.contains(".webp")) {
            return "image/webp";
        }
        if (lower.contains(".gif")) {
            return "image/gif";
        }
        return "image/png";
    }

    private String resolveFileExtension(String contentType, String sourceImageUrl) {
        String lowerContentType = contentType.toLowerCase(Locale.ROOT);
        if (lowerContentType.contains("jpeg") || lowerContentType.contains("jpg")) {
            return ".jpg";
        }
        if (lowerContentType.contains("webp")) {
            return ".webp";
        }
        if (lowerContentType.contains("gif")) {
            return ".gif";
        }
        if (lowerContentType.contains("png")) {
            return ".png";
        }

        String lowerUrl = sourceImageUrl.toLowerCase(Locale.ROOT);
        if (lowerUrl.contains(".jpg") || lowerUrl.contains(".jpeg")) {
            return ".jpg";
        }
        if (lowerUrl.contains(".webp")) {
            return ".webp";
        }
        if (lowerUrl.contains(".gif")) {
            return ".gif";
        }
        return ".png";
    }

    private String normalizeKeyPrefix(String keyPrefixValue) {
        if (keyPrefixValue == null || keyPrefixValue.isBlank()) {
            return "images";
        }
        String normalized = keyPrefixValue.trim();
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.isBlank() ? "images" : normalized;
    }

    private String truncateForLog(String value) {
        if (value == null || value.length() <= 260) {
            return value;
        }
        return value.substring(0, 260) + "...";
    }

    private record DownloadedImage(byte[] content, String contentType, String fileExtension) {
    }
}
