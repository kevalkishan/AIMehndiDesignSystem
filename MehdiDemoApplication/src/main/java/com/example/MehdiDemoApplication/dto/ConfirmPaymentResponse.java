package com.example.MehdiDemoApplication.dto;

public record ConfirmPaymentResponse(
        String orderRef,
        String status,
        int creditsBalance,
        String guestToken
) {
}
