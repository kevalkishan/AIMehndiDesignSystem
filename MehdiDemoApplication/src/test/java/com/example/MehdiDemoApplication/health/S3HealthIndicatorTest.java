package com.example.MehdiDemoApplication.health;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.health.contributor.Health;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Collections;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class S3HealthIndicatorTest {

    @Mock
    private S3Client s3Client;

    @Test
    void health_shouldBeUp_whenS3IsDisabled() {
        S3HealthIndicator indicator = new S3HealthIndicator(provider(null), false, "", "ap-south-1");

        Health health = indicator.health();

        assertEquals("UP", health.getStatus().getCode());
        assertEquals(false, health.getDetails().get("enabled"));
        assertEquals("S3 storage is disabled", health.getDetails().get("reason"));
    }

    @Test
    void health_shouldBeDown_whenBucketNameIsMissing() {
        S3HealthIndicator indicator = new S3HealthIndicator(provider(s3Client), true, " ", "ap-south-1");

        Health health = indicator.health();

        assertEquals("DOWN", health.getStatus().getCode());
        assertEquals("Bucket name is missing", health.getDetails().get("reason"));
    }

    @Test
    void health_shouldBeUp_whenHeadBucketSucceeds() {
        S3HealthIndicator indicator = new S3HealthIndicator(provider(s3Client), true, "mehdiapp-dev-images", "ap-south-1");

        Health health = indicator.health();

        assertEquals("UP", health.getStatus().getCode());
        assertEquals(true, health.getDetails().get("enabled"));
        assertEquals("mehdiapp-dev-images", health.getDetails().get("bucket"));
        verify(s3Client).headBucket(any(HeadBucketRequest.class));
    }

    @Test
    void health_shouldBeDown_whenHeadBucketFails() {
        doThrow(S3Exception.builder().message("forbidden").build())
                .when(s3Client)
                .headBucket(any(HeadBucketRequest.class));

        S3HealthIndicator indicator = new S3HealthIndicator(provider(s3Client), true, "mehdiapp-dev-images", "ap-south-1");

        Health health = indicator.health();

        assertEquals("DOWN", health.getStatus().getCode());
        assertEquals("mehdiapp-dev-images", health.getDetails().get("bucket"));
        assertTrue(health.getDetails().containsKey("error"));
    }

    private ObjectProvider<S3Client> provider(S3Client client) {
        return new ObjectProvider<>() {
            @Override
            public S3Client getObject(Object... args) {
                return client;
            }

            @Override
            public S3Client getIfAvailable() {
                return client;
            }

            @Override
            public S3Client getIfUnique() {
                return client;
            }

            @Override
            public Iterator<S3Client> iterator() {
                return client == null ? Collections.emptyIterator() : Collections.singleton(client).iterator();
            }
        };
    }
}
