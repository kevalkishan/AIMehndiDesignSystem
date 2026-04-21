package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.config.StructuredPromptProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class StructuredPromptBuilder {

    private static final Pattern CAPITALIZED_TOKEN_PATTERN = Pattern.compile("\\b[A-Z][a-zA-Z]{2,}\\b");

    private final boolean enabled;
    private final PromptQualityProfile qualityProfile;
    private final String promptVersion;
    private final String taskLine;
    private final String instructionPriorityLine;
    private final String motifsLine;
    private final String lineQualityLine;
    private final String compositionLine;
    private final String sceneScopeLine;
    private final String defaultStyleGuidance;
    private final String defaultAreaGuidance;
    private final String defaultComplexityGuidance;
    private final String personalizationDefaultLine;
    private final String personalizationTemplate;
    private final String personalizationFallbackLine;
    private final String textPolicyWithPersonalization;
    private final String textPolicyWithoutPersonalization;
    private final String avoidWithPersonalization;
    private final String avoidWithoutPersonalization;
    private final String framingDefault;
    private final String qualityFastLine;
    private final String qualityBalancedLine;
    private final String qualityPremiumLine;
    private final Map<String, String> styleGuidanceByKey;
    private final Map<String, String> areaGuidanceByKey;
    private final Map<String, String> complexityGuidanceByKey;
    private final Map<String, String> framingByAreaKey;
    private final List<String> personalizationStopWords;
    private final List<String> personalizationKeywords;

    @Autowired
    public StructuredPromptBuilder(StructuredPromptProperties configuredProperties) {
        this(configuredProperties, StructuredPromptProperties.defaults());
    }

    StructuredPromptBuilder(StructuredPromptProperties configuredProperties, StructuredPromptProperties defaults) {
        this.enabled = configuredProperties.isStructuredEnabled();
        this.qualityProfile = PromptQualityProfile.fromValue(configuredProperties.getQualityProfile());
        this.promptVersion = pick(configuredProperties.getVersion(), defaults.getVersion());

        this.taskLine = pick(configuredProperties.getTaskLine(), defaults.getTaskLine());
        this.instructionPriorityLine = pick(configuredProperties.getInstructionPriorityLine(), defaults.getInstructionPriorityLine());
        this.motifsLine = pick(configuredProperties.getMotifsLine(), defaults.getMotifsLine());
        this.lineQualityLine = pick(configuredProperties.getLineQualityLine(), defaults.getLineQualityLine());
        this.compositionLine = pick(configuredProperties.getCompositionLine(), defaults.getCompositionLine());
        this.sceneScopeLine = pick(configuredProperties.getSceneScopeLine(), defaults.getSceneScopeLine());
        this.defaultStyleGuidance = pick(configuredProperties.getDefaultStyleGuidance(), defaults.getDefaultStyleGuidance());
        this.defaultAreaGuidance = pick(configuredProperties.getDefaultAreaGuidance(), defaults.getDefaultAreaGuidance());
        this.defaultComplexityGuidance = pick(configuredProperties.getDefaultComplexityGuidance(), defaults.getDefaultComplexityGuidance());

        this.personalizationDefaultLine = pick(configuredProperties.getPersonalizationDefaultLine(), defaults.getPersonalizationDefaultLine());
        this.personalizationTemplate = pick(configuredProperties.getPersonalizationTemplate(), defaults.getPersonalizationTemplate());
        this.personalizationFallbackLine = pick(configuredProperties.getPersonalizationFallbackLine(), defaults.getPersonalizationFallbackLine());

        this.textPolicyWithPersonalization = pick(configuredProperties.getTextPolicyWithPersonalization(), defaults.getTextPolicyWithPersonalization());
        this.textPolicyWithoutPersonalization = pick(configuredProperties.getTextPolicyWithoutPersonalization(), defaults.getTextPolicyWithoutPersonalization());
        this.avoidWithPersonalization = pick(configuredProperties.getAvoidWithPersonalization(), defaults.getAvoidWithPersonalization());
        this.avoidWithoutPersonalization = pick(configuredProperties.getAvoidWithoutPersonalization(), defaults.getAvoidWithoutPersonalization());

        this.framingDefault = pick(configuredProperties.getFramingDefault(), defaults.getFramingDefault());
        this.qualityFastLine = pick(configuredProperties.getQualityFastLine(), defaults.getQualityFastLine());
        this.qualityBalancedLine = pick(configuredProperties.getQualityBalancedLine(), defaults.getQualityBalancedLine());
        this.qualityPremiumLine = pick(configuredProperties.getQualityPremiumLine(), defaults.getQualityPremiumLine());

        this.styleGuidanceByKey = normalizedMap(configuredProperties.getStyleGuidance(), defaults.getStyleGuidance());
        this.areaGuidanceByKey = normalizedMap(configuredProperties.getAreaGuidance(), defaults.getAreaGuidance());
        this.complexityGuidanceByKey = normalizedMap(configuredProperties.getComplexityGuidance(), defaults.getComplexityGuidance());
        this.framingByAreaKey = normalizedMap(configuredProperties.getFramingByArea(), defaults.getFramingByArea());

        this.personalizationStopWords = normalizedList(configuredProperties.getPersonalizationStopWords(), defaults.getPersonalizationStopWords());
        this.personalizationKeywords = normalizedList(configuredProperties.getPersonalizationKeywords(), defaults.getPersonalizationKeywords());
    }

    public String buildPrompt(String prompt, String style, String area, String complexity) {
        String cleanPrompt = normalizeInput(prompt);
        String cleanStyle = normalizeInput(style);
        String cleanArea = normalizeInput(area);
        String cleanComplexity = normalizeInput(complexity);

        if (!enabled) {
            return legacyPrompt(cleanPrompt, cleanStyle, cleanArea, cleanComplexity);
        }

        String styleGuidance = styleGuidanceByKey.getOrDefault(cleanStyle.toLowerCase(Locale.ROOT), defaultStyleGuidance);
        String areaGuidance = areaGuidanceByKey.getOrDefault(cleanArea.toLowerCase(Locale.ROOT), defaultAreaGuidance);
        String complexityGuidance = complexityGuidanceByKey.getOrDefault(cleanComplexity.toLowerCase(Locale.ROOT), defaultComplexityGuidance);

        return String.join("\n",
                "Prompt-Version: " + promptVersion,
                taskLine,
                instructionPriorityLine,
                "User Intent: " + cleanPrompt,
                "Style: " + cleanStyle + ". " + styleGuidance,
                "Placement Area: " + cleanArea + ". " + areaGuidance,
                "Complexity: " + cleanComplexity + ". " + complexityGuidance,
                personalizationLine(cleanPrompt),
                motifsLine,
                lineQualityLine,
                compositionLine,
                "Framing: " + handFramingConstraint(cleanArea),
                sceneScopeLine,
                textPolicyLine(cleanPrompt),
                qualityLine(),
                avoidLine(cleanPrompt)
        );
    }

    private String qualityLine() {
        return switch (qualityProfile) {
            case FAST -> qualityFastLine;
            case PREMIUM -> qualityPremiumLine;
            case BALANCED -> qualityBalancedLine;
        };
    }

    private String legacyPrompt(String prompt, String style, String area, String complexity) {
        return String.format(
                "%s%n%n%s%nStyle: %s%nArea: %s%nComplexity: %s%nFraming: %s%n%s%n%s%n%s%nCreate a photorealistic, high-quality mehndi design render.",
                prompt,
                instructionPriorityLine,
                style,
                area,
                complexity,
                handFramingConstraint(area),
                sceneScopeLine,
                textPolicyLine(prompt),
                avoidLine(prompt)
        );
    }

    private String handFramingConstraint(String area) {
        String key = normalizeKey(area);
        return framingByAreaKey.getOrDefault(key, framingDefault);
    }

    private String normalizeInput(String value) {
        if (value == null || value.isBlank()) {
            return "Not specified";
        }
        return value.trim().replaceAll("\\s+", " ");
    }

    private String personalizationLine(String prompt) {
        if (!isPersonalizationRequested(prompt)) {
            return personalizationDefaultLine;
        }
        List<String> names = extractLikelyNames(prompt);
        if (names.isEmpty()) {
            return personalizationFallbackLine;
        }
        return personalizationTemplate.formatted(String.join(", ", names));
    }

    private String textPolicyLine(String prompt) {
        if (isPersonalizationRequested(prompt)) {
            return textPolicyWithPersonalization;
        }
        return textPolicyWithoutPersonalization;
    }

    private String avoidLine(String prompt) {
        if (isPersonalizationRequested(prompt)) {
            return avoidWithPersonalization;
        }
        return avoidWithoutPersonalization;
    }

    private boolean isPersonalizationRequested(String prompt) {
        String lowered = prompt.toLowerCase(Locale.ROOT);
        if (personalizationKeywords.stream().anyMatch(lowered::contains)) {
            return true;
        }
        return lowered.contains(" with ") && !extractLikelyNames(prompt).isEmpty();
    }

    private List<String> extractLikelyNames(String prompt) {
        Matcher matcher = CAPITALIZED_TOKEN_PATTERN.matcher(prompt);
        ArrayList<String> names = new ArrayList<>();
        while (matcher.find()) {
            String token = matcher.group();
            String lowered = token.toLowerCase(Locale.ROOT);
            if (personalizationStopWords.contains(lowered)) {
                continue;
            }
            if (!names.contains(token)) {
                names.add(token);
            }
        }
        return names;
    }

    private String pick(String current, String fallback) {
        if (current == null || current.isBlank()) {
            return fallback;
        }
        return current.trim();
    }

    private Map<String, String> normalizedMap(Map<String, String> configured, Map<String, String> defaults) {
        Map<String, String> source = (configured == null || configured.isEmpty()) ? defaults : configured;
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : source.entrySet()) {
            String key = normalizeKey(entry.getKey());
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (!key.isBlank() && !value.isBlank()) {
                normalized.put(key, value);
            }
        }
        return normalized;
    }

    private List<String> normalizedList(List<String> configured, List<String> defaults) {
        List<String> source = (configured == null || configured.isEmpty()) ? defaults : configured;
        List<String> normalized = new ArrayList<>();
        for (String item : source) {
            if (item == null || item.isBlank()) {
                continue;
            }
            normalized.add(item.trim().toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    private String normalizeKey(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim()
                .toLowerCase(Locale.ROOT)
                .replace('-', ' ')
                .replace('_', ' ')
                .replaceAll("\\s+", " ");
    }
}
