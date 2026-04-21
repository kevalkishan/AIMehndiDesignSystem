package com.example.MehdiDemoApplication.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateOrderRequest(
        @NotBlank String planCode,
        @Min(1) @Max(100) Integer quantity
) {
}
