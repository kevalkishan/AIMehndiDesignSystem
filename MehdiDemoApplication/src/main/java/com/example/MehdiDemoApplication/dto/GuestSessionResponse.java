package com.example.MehdiDemoApplication.dto;

import java.util.Date;

public record GuestSessionResponse(
        String token,
        String guestId,
        String role,
        Date expiresAt
) {
}

