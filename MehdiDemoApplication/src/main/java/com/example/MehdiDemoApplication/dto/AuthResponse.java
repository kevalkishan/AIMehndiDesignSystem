package com.example.MehdiDemoApplication.dto;

public record AuthResponse(
        String token,
        Long userId,
        String email,
        String role,
        int credits
) {
}
