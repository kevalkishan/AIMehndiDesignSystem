package com.example.MehdiDemoApplication.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPaymentResponse(
        String orderRef,
        String planCode,
        String planType,
        int quantity,
        BigDecimal amountInr,
        String status,
        String userEmail,
        String guestToken,
        LocalDateTime createdAt,
        LocalDateTime paidAt
) {
}
