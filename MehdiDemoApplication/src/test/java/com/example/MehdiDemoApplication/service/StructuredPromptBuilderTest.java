package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.config.StructuredPromptProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuredPromptBuilderTest {

    @Test
    void buildPrompt_shouldGenerateStructuredPrompt_whenEnabled() {
        StructuredPromptProperties properties = StructuredPromptProperties.defaults();
        properties.setQualityProfile("PREMIUM");
        properties.setVersion("v2.1");
        StructuredPromptBuilder builder = new StructuredPromptBuilder(properties);

        String prompt = builder.buildPrompt(
                "Bridal floral arabic fusion",
                "Bridal",
                "Full Hands",
                "Heavy"
        );

        assertTrue(prompt.contains("Prompt-Version: v2.1"));
        assertTrue(prompt.contains("Task: Generate a professional mehndi (henna) design image."));
        assertTrue(prompt.contains("Style: Bridal."));
        assertTrue(prompt.contains("Placement Area: Full Hands."));
        assertTrue(prompt.contains("Complexity: Heavy."));
        assertTrue(prompt.contains("Render Goal: maximum detail and polish"));
        assertTrue(prompt.contains("Avoid: blurry lines"));
    }

    @Test
    void buildPrompt_shouldFallbackForUnknownOptions() {
        StructuredPromptBuilder builder = new StructuredPromptBuilder(StructuredPromptProperties.defaults());

        String prompt = builder.buildPrompt(
                "  Custom event pattern  ",
                "Experimental",
                "Arm",
                "Dense"
        );

        assertTrue(prompt.contains("User Intent: Custom event pattern"));
        assertTrue(prompt.contains("Style: Experimental."));
        assertTrue(prompt.contains("Placement Area: Arm."));
        assertTrue(prompt.contains("Complexity: Dense."));
        assertTrue(prompt.contains("Render Goal: high-quality output balancing detail density"));
    }

    @Test
    void buildPrompt_shouldUseLegacyFormat_whenStructuredPromptIsDisabled() {
        StructuredPromptProperties properties = StructuredPromptProperties.defaults();
        properties.setStructuredEnabled(false);
        properties.setQualityProfile("FAST");
        StructuredPromptBuilder builder = new StructuredPromptBuilder(properties);

        String prompt = builder.buildPrompt(
                "Minimal Arabic look",
                "Arabic",
                "Back Hand",
                "Simple"
        );

        assertTrue(prompt.contains("Style: Arabic"));
        assertTrue(prompt.contains("Area: Back Hand"));
        assertTrue(prompt.contains("Complexity: Simple"));
        assertTrue(prompt.contains("Scene Scope: only hands in frame."));
        assertTrue(prompt.contains("Create a photorealistic, high-quality mehndi design render."));
    }

    @Test
    void buildPrompt_shouldEnforceFullHandsFraming() {
        StructuredPromptBuilder builder = new StructuredPromptBuilder(StructuredPromptProperties.defaults());

        String prompt = builder.buildPrompt(
                "Traditional wedding design",
                "Traditional",
                "Full Hands",
                "Heavy"
        );

        assertTrue(prompt.contains("Framing: Show only full hands (fingers through wrist) as requested."));
        assertTrue(prompt.contains("Scene Scope: only hands in frame. Do not include home, building, room, furniture, landscape, or extra objects."));
    }

    @Test
    void buildPrompt_shouldEnforceHalfHandsFraming() {
        StructuredPromptBuilder builder = new StructuredPromptBuilder(StructuredPromptProperties.defaults());

        String prompt = builder.buildPrompt(
                "Simple modern pattern",
                "Minimalist",
                "Half Hands",
                "Simple"
        );

        assertTrue(prompt.contains("Framing: Show only half hands (fingers through mid-palm) as requested."));
        assertTrue(prompt.contains("Do not expand to full hands."));
    }

    @Test
    void buildPrompt_shouldPreserveUserNames_whenPersonalizationIsRequested() {
        StructuredPromptBuilder builder = new StructuredPromptBuilder(StructuredPromptProperties.defaults());

        String prompt = builder.buildPrompt(
                "Very minimal Mehidi design for engagment Aditya with Anjali",
                "Minimalist",
                "Half Hands",
                "Simple"
        );

        assertTrue(prompt.contains("Instruction Priority: Follow User Intent strictly."));
        assertTrue(prompt.contains("Personalization (MANDATORY): include these names/initials inside the mehndi pattern: Aditya, Anjali."));
        assertTrue(prompt.contains("Text Policy: include only requested names/initials as part of the design; do not add unrelated text."));
        assertTrue(prompt.contains("Avoid: blurry lines"));
        assertTrue(prompt.contains("random words"));
    }

    @Test
    void buildPrompt_shouldUseConfiguredGuidanceOverrides() {
        StructuredPromptProperties properties = StructuredPromptProperties.defaults();
        properties.getStyleGuidance().put("minimalist", "Configured minimalist guidance from properties.");
        properties.getFramingByArea().put("half hands", "Configured framing for half hands only.");
        properties.setSceneScopeLine("Configured scene scope.");
        StructuredPromptBuilder builder = new StructuredPromptBuilder(properties);

        String prompt = builder.buildPrompt(
                "Minimal prompt",
                "Minimalist",
                "Half Hands",
                "Simple"
        );

        assertTrue(prompt.contains("Style: Minimalist. Configured minimalist guidance from properties."));
        assertTrue(prompt.contains("Framing: Configured framing for half hands only."));
        assertTrue(prompt.contains("Configured scene scope."));
    }
}
