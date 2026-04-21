package com.example.MehdiDemoApplication.dto;

import java.time.LocalDateTime;

public record AdminGenerationRecordResponse(
        Long id,
        String ownerType,
        Long userId,
        String userEmail,
        String guestToken,
        String prompt,
        String style,
        String area,
        String complexity,
        String imageStorageKey,
        LocalDateTime createdAt
) {
}
