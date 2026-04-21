package com.example.MehdiDemoApplication.dto;

public record UserProfileResponse(
        Long id,
        String email,
        String role,
        int credits
) {
}
