package com.example.MehdiDemoApplication.service;

public enum PromptQualityProfile {
    FAST,
    BALANCED,
    PREMIUM;

    public static PromptQualityProfile fromValue(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return BALANCED;
        }
        try {
            return PromptQualityProfile.valueOf(rawValue.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return BALANCED;
        }
    }
}
