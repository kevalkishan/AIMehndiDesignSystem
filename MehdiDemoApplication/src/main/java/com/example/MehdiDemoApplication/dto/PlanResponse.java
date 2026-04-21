package com.example.MehdiDemoApplication.dto;

import java.math.BigDecimal;

public record PlanResponse(
        String code,
        String displayName,
        String planType,
        int creditsPerCycle,
        BigDecimal priceInr,
        boolean active
) {
}
