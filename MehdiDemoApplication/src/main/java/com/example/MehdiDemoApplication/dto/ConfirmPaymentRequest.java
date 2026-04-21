package com.example.MehdiDemoApplication.dto;

import jakarta.validation.constraints.NotBlank;

public record ConfirmPaymentRequest(
        @NotBlank String orderRef,
        @NotBlank String razorpayPaymentId,
        String razorpaySignature
) {
}
