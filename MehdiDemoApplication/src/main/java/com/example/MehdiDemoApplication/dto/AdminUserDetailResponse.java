package com.example.MehdiDemoApplication.dto;

import java.time.LocalDateTime;

public record AdminUserDetailResponse(
        Long id,
        String email,
        String role,
        int credits,
        LocalDateTime createdAt
) {
}
