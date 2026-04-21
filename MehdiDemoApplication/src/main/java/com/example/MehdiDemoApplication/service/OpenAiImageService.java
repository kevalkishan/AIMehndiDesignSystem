package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.config.StructuredPromptProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "openai", matchIfMissing = true)
public class OpenAiImageService implements AiImageService {

    private static final Logger log = LoggerFactory.getLogger(OpenAiImageService.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String model;
    private final String size;
    private final String quality;
    private final String responseFormat;
    private final StructuredPromptBuilder promptBuilder;

    @Autowired
    public OpenAiImageService(
            @Value("${app.ai.openai.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${app.ai.openai.api-key:${OPENAI_API_KEY:}}") String apiKey,
            @Value("${app.ai.openai.model:dall-e-3}") String model,
            @Value("${app.ai.openai.size:1024x1024}") String size,
            @Value("${app.ai.openai.quality:}") String quality,
            @Value("${app.ai.openai.response-format:url}") String responseFormat,
            StructuredPromptBuilder promptBuilder
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.size = size;
        this.quality = quality == null ? "" : quality.trim();
        this.responseFormat = responseFormat == null ? "" : responseFormat.trim();
        this.promptBuilder = promptBuilder;
    }

    OpenAiImageService(
            String baseUrl,
            String apiKey,
            String model,
            String size,
            String quality,
            String responseFormat
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.size = size;
        this.quality = quality == null ? "" : quality.trim();
        this.responseFormat = responseFormat == null ? "" : responseFormat.trim();
        this.promptBuilder = new StructuredPromptBuilder(StructuredPromptProperties.defaults());
    }

    @Override
    public String generateImage(String prompt, String style, String area, String complexity) {
        if (apiKey.isBlank()) {
            log.error("Image generation failed because OPENAI_API_KEY is missing");
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "OPENAI_API_KEY is missing. Set app.ai.openai.api-key or OPENAI_API_KEY."
            );
        }

        log.info("Calling image provider model={} size={} quality={} responseFormat={} style={} area={} complexity={}",
                model, size, quality.isBlank() ? "default" : quality, responseFormat, style, area, complexity);

        String finalPrompt = promptBuilder.buildPrompt(prompt, style, area, complexity);
        log.debug("Built structured prompt length={}", finalPrompt.length());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("prompt", finalPrompt);
        payload.put("size", size);
        if (!quality.isBlank()) {
            payload.put("quality", quality);
        }
        if (!responseFormat.isBlank()) {
            payload.put("response_format", responseFormat);
        }

        try {
            OpenAiImageResponse response = restClient.post()
                    .uri("/images/generations")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(OpenAiImageResponse.class);

            if (response == null || response.data() == null || response.data().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Image provider returned an empty response.");
            }

            OpenAiImageData imageData = response.data().get(0);

            String imageUrl = imageData.url();
            if (imageUrl != null && !imageUrl.isBlank()) {
                log.info("Image provider call succeeded imageUrl={}", imageUrl);
                return imageUrl;
            }

            String b64Json = imageData.b64Json();
            if (b64Json != null && !b64Json.isBlank()) {
                log.info("Image provider call succeeded with b64_json payloadLength={}", b64Json.length());
                return "data:image/png;base64," + b64Json;
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Image provider did not return image content (url or b64_json)."
            );
        } catch (RestClientResponseException ex) {
            log.warn("Image provider returned HTTP error status={} bodyLength={}",
                    ex.getStatusCode().value(),
                    ex.getResponseBodyAsString() == null ? 0 : ex.getResponseBodyAsString().length());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, providerErrorMessage(ex), ex);
        } catch (ResponseStatusException ex) {
            log.warn("Image provider response rejected: {}", ex.getReason());
            throw ex;
        } catch (Exception ex) {
            log.error("Image provider call failed unexpectedly", ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Image provider call failed.", ex);
        }
    }

    private String providerErrorMessage(RestClientResponseException ex) {
        String body = ex.getResponseBodyAsString();
        if (body == null || body.isBlank()) {
            return "Image provider error " + ex.getStatusCode().value();
        }
        String sanitizedBody = body.replaceAll("\\s+", " ").trim();
        if (sanitizedBody.length() > 300) {
            sanitizedBody = sanitizedBody.substring(0, 300) + "...";
        }
        return "Image provider error " + ex.getStatusCode().value() + ": " + sanitizedBody;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OpenAiImageResponse(List<OpenAiImageData> data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OpenAiImageData(
            String url,
            @JsonProperty("b64_json") String b64Json
    ) {
    }
}
