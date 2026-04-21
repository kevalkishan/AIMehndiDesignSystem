package com.example.MehdiDemoApplication.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record GuestOrderRequest(
        @Min(1) @Max(100) int quantity
) {
}
