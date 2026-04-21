package com.example.MehdiDemoApplication.dto;

import java.time.LocalDateTime;

public record GenerationResponse(
        Long id,
        String prompt,
        String style,
        String area,
        String complexity,
        String imageUrl,
        LocalDateTime createdAt
) {
}
