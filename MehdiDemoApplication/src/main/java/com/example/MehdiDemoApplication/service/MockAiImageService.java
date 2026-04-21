package com.example.MehdiDemoApplication.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "mock")
public class MockAiImageService implements AiImageService {

    @Value("${app.ai.mock.image-url:http://localhost:8080/mock/mock-mehidi.webp}")
    private String mockImageUrl;

    @Override
    public String generateImage(String prompt, String style, String area, String complexity) {
        return mockImageUrl;
    }
}
