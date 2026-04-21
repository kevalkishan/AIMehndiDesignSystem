package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.model.OwnerType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.storage.s3.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpImageStorageService implements ImageStorageService {

    @Override
    public String storeGeneratedImage(String sourceImageUrl, OwnerType ownerType, Long userId, String guestToken) {
        return sourceImageUrl;
    }

    @Override
    public String resolveImageUrl(String storedImageReference) {
        return storedImageReference;
    }
}
