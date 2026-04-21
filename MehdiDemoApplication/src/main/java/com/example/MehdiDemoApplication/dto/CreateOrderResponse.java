package com.example.MehdiDemoApplication.dto;

import java.math.BigDecimal;

public record CreateOrderResponse(
        String orderRef,
        String razorpayOrderId,
        String razorpayKeyId,
        BigDecimal amountInr,
        String planCode,
        int creditsOnSuccess,
        String guestToken
) {
}
