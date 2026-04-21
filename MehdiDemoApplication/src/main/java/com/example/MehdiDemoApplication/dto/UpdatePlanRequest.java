package com.example.MehdiDemoApplication.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record UpdatePlanRequest(
        String displayName,
        @Min(1) Integer creditsPerCycle,
        @DecimalMin("1.00") BigDecimal priceInr,
        Boolean active
) {
}
