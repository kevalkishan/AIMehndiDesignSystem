package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.model.OwnerType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class S3ImageStorageServiceTest {

    @Mock
    private S3Client s3Client;

    @Mock
    private S3Presigner s3Presigner;

    @Test
    void storeGeneratedImage_shouldUploadToS3_whenSourceIsBase64DataUrl() {
        S3ImageStorageService service = new S3ImageStorageService(
                s3Client,
                s3Presigner,
                "bucket-test",
                "images",
                30
        );

        String resultKey = service.storeGeneratedImage(
                "data:image/png;base64,aGVsbG8=",
                OwnerType.USER,
                7L,
                null
        );

        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client, times(1)).putObject(requestCaptor.capture(), any(RequestBody.class));

        PutObjectRequest putRequest = requestCaptor.getValue();
        assertEquals("bucket-test", putRequest.bucket());
        assertEquals("image/png", putRequest.contentType());
        assertTrue(putRequest.key().startsWith("images/user/"));
        assertTrue(putRequest.key().contains("user-7-"));
        assertTrue(putRequest.key().endsWith(".png"));
        assertEquals(putRequest.key(), resultKey);
    }

    @Test
    void storeGeneratedImage_shouldFail_whenDataUrlIsInvalid() {
        S3ImageStorageService service = new S3ImageStorageService(
                s3Client,
                s3Presigner,
                "bucket-test",
                "images",
                30
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.storeGeneratedImage("data:image/png;base64,not@@base64", OwnerType.USER, 1L, null)
        );

        assertEquals(HttpStatus.BAD_GATEWAY.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("invalid base64"));
    }
}
