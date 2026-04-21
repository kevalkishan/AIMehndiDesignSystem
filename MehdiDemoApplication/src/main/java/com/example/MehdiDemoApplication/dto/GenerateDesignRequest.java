package com.example.MehdiDemoApplication.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GenerateDesignRequest(
        @NotBlank @Size(min = 5, max = 1000) String prompt,
        @NotBlank String style,
        @NotBlank String area,
        @NotBlank String complexity
) {
}
