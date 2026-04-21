package com.example.MehdiDemoApplication.health;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;

@Component
public class S3HealthIndicator implements HealthIndicator {

    private final ObjectProvider<S3Client> s3ClientProvider;
    private final boolean s3Enabled;
    private final String bucketName;
    private final String region;

    public S3HealthIndicator(
            ObjectProvider<S3Client> s3ClientProvider,
            @Value("${app.storage.s3.enabled:false}") boolean s3Enabled,
            @Value("${app.storage.s3.bucket:}") String bucketName,
            @Value("${app.storage.s3.region:}") String region
    ) {
        this.s3ClientProvider = s3ClientProvider;
        this.s3Enabled = s3Enabled;
        this.bucketName = bucketName == null ? "" : bucketName.trim();
        this.region = region == null ? "" : region.trim();
    }

    @Override
    public Health health() {
        if (!s3Enabled) {
            return Health.up()
                    .withDetail("enabled", false)
                    .withDetail("reason", "S3 storage is disabled")
                    .build();
        }

        if (bucketName.isBlank()) {
            return Health.down()
                    .withDetail("enabled", true)
                    .withDetail("reason", "Bucket name is missing")
                    .build();
        }

        S3Client s3Client = s3ClientProvider.getIfAvailable();
        if (s3Client == null) {
            return Health.down()
                    .withDetail("enabled", true)
                    .withDetail("bucket", bucketName)
                    .withDetail("region", region)
                    .withDetail("reason", "S3Client bean is not available")
                    .build();
        }

        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
            return Health.up()
                    .withDetail("enabled", true)
                    .withDetail("bucket", bucketName)
                    .withDetail("region", region)
                    .build();
        } catch (Exception ex) {
            return Health.down(ex)
                    .withDetail("enabled", true)
                    .withDetail("bucket", bucketName)
                    .withDetail("region", region)
                    .build();
        }
    }
}
