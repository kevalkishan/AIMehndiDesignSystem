package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.model.OwnerType;

public interface ImageStorageService {
    String storeGeneratedImage(String sourceImageUrl, OwnerType ownerType, Long userId, String guestToken);

    String resolveImageUrl(String storedImageReference);
}
