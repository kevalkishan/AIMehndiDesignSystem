package com.example.MehdiDemoApplication.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Locale;

@Service
public class RazorpayApiService implements RazorpayService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayApiService.class);

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.razorpay.enabled:false}")
    private boolean enabled;

    @Value("${app.razorpay.base-url:https://api.razorpay.com/v1}")
    private String baseUrl;

    @Value("${app.razorpay.key-id:}")
    private String keyId;

    @Value("${app.razorpay.key-secret:}")
    private String keySecret;

    public RazorpayApiService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public String createOrderId(BigDecimal amountInr, String receipt) {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay is disabled");
        }
        validateCredentials();

        long amountPaise = toPaise(amountInr);
        String payload = """
                {"amount":%d,"currency":"INR","receipt":"%s","payment_capture":1}
                """.formatted(amountPaise, sanitizeReceipt(receipt));

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/orders"))
                .header("Authorization", basicAuthHeader())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Razorpay order create failed status={} body={}", response.statusCode(), response.body());
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to create Razorpay order");
            }
            JsonNode json = objectMapper.readTree(response.body());
            JsonNode idNode = json.get("id");
            if (idNode == null || idNode.asText().isBlank()) {
                log.error("Razorpay order create response missing id body={}", response.body());
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid Razorpay order response");
            }
            return idNode.asText();
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Razorpay order create request failed", ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to create Razorpay order");
        }
    }

    @Override
    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        if (razorpayOrderId == null || razorpayOrderId.isBlank()
                || razorpayPaymentId == null || razorpayPaymentId.isBlank()
                || razorpaySignature == null || razorpaySignature.isBlank()) {
            return false;
        }
        validateCredentials();

        String payload = razorpayOrderId + "|" + razorpayPaymentId;
        String expected = hmacSha256(payload, keySecret);
        String provided = razorpaySignature.trim().toLowerCase(Locale.ROOT);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }

    private long toPaise(BigDecimal amountInr) {
        try {
            return amountInr.movePointRight(2).longValueExact();
        } catch (ArithmeticException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment amount");
        }
    }

    private String sanitizeReceipt(String receipt) {
        if (receipt == null || receipt.isBlank()) {
            return "order-" + System.currentTimeMillis();
        }
        String clean = receipt.trim();
        if (clean.length() <= 40) {
            return clean;
        }
        return clean.substring(0, 40);
    }

    private String basicAuthHeader() {
        String token = keyId + ":" + keySecret;
        return "Basic " + Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
    }

    private void validateCredentials() {
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Razorpay credentials are not configured");
        }
    }

    private String hmacSha256(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to verify payment signature");
        }
    }
}
