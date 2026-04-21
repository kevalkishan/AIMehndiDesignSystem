package com.example.MehdiDemoApplication.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "app.ai.prompt")
public class StructuredPromptProperties {

    private boolean structuredEnabled = true;
    private String qualityProfile = "BALANCED";
    private String version = "v2";

    private String taskLine = "Task: Generate a professional mehndi (henna) design image.";
    private String instructionPriorityLine = "Instruction Priority: Follow User Intent strictly. Preserve requested personalization details.";
    private String motifsLine = "Motifs: paisley, mandala, floral vines, lace filigree, fingertip accents.";
    private String lineQualityLine = "Line Quality: crisp, clean, consistent, fine-detail henna lines with sharp edges.";
    private String compositionLine = "Composition: natural hand anatomy, balanced symmetry, proper finger proportions, no crop of key details.";
    private String sceneScopeLine = "Scene Scope: only hands in frame. Do not include home, building, room, furniture, landscape, or extra objects.";

    private String defaultStyleGuidance = "Use polished mehndi strokes with balanced motif repetition and natural hand flow.";
    private String defaultAreaGuidance = "Adapt coverage to the requested body area while preserving composition clarity.";
    private String defaultComplexityGuidance = "Keep details balanced to match requested complexity.";

    private String personalizationDefaultLine = "Personalization: none required unless explicitly requested by the user.";
    private String personalizationTemplate = "Personalization (MANDATORY): include these names/initials inside the mehndi pattern: %s.";
    private String personalizationFallbackLine = "Personalization (MANDATORY): include user-requested names or initials inside the mehndi pattern.";

    private String textPolicyWithPersonalization = "Text Policy: include only requested names/initials as part of the design; do not add unrelated text.";
    private String textPolicyWithoutPersonalization = "Text Policy: no text in design unless user explicitly asks for names/initials.";

    private String avoidWithPersonalization = "Avoid: blurry lines, smudged texture, distorted anatomy, extra fingers, watermark, logo, random words, low contrast, non-hand scene elements.";
    private String avoidWithoutPersonalization = "Avoid: blurry lines, smudged texture, distorted anatomy, extra fingers, watermark, text, logo, low contrast, non-hand scene elements.";

    private String framingDefault = "Show only the requested hand/foot area and exclude unrelated scene elements.";
    private Map<String, String> framingByArea = new LinkedHashMap<>();

    private String qualityFastLine = "Render Goal: deliver a clean concept quickly while preserving readability and hand structure.";
    private String qualityBalancedLine = "Render Goal: high-quality output balancing detail density, clarity, and generation speed.";
    private String qualityPremiumLine = "Render Goal: maximum detail and polish with rich ornamentation, premium realism, and consistent micro-pattern precision.";

    private Map<String, String> styleGuidance = new LinkedHashMap<>();
    private Map<String, String> areaGuidance = new LinkedHashMap<>();
    private Map<String, String> complexityGuidance = new LinkedHashMap<>();

    private List<String> personalizationStopWords = new ArrayList<>();
    private List<String> personalizationKeywords = new ArrayList<>();

    public static StructuredPromptProperties defaults() {
        StructuredPromptProperties p = new StructuredPromptProperties();

        p.getStyleGuidance().put("floral", "Use layered floral motifs with flowing vine connectors and elegant petal rhythm.");
        p.getStyleGuidance().put("arabic", "Use bold Arabic strokes with negative space, sweeping curves, and elongated paisley trails.");
        p.getStyleGuidance().put("bridal", "Use rich bridal detail with dense fills, mandala accents, and premium ceremonial styling.");
        p.getStyleGuidance().put("minimalist", "Use clean minimalist strokes, open space, and selective focal details.");
        p.getStyleGuidance().put("traditional", "Use classic South Asian patterns with paisley, jaali lattice, and balanced symmetry.");
        p.getStyleGuidance().put("custom", "Blend requested motifs while maintaining coherent line hierarchy and hand flow.");

        p.getAreaGuidance().put("full hands", "Cover fingers to wrist with cohesive transitions and balanced focal zones.");
        p.getAreaGuidance().put("half hands", "Focus detail from fingers to mid-palm with graceful tapering near the wrist.");
        p.getAreaGuidance().put("back hand", "Prioritize central motif and finger articulation while keeping natural hand proportions.");
        p.getAreaGuidance().put("feet", "Design ankle-to-toe flow with elegant spacing and toe-level fine detail.");

        p.getComplexityGuidance().put("simple", "Keep design light with clear spacing and controlled motif count.");
        p.getComplexityGuidance().put("medium", "Use moderate density, layered elements, and clear visual hierarchy.");
        p.getComplexityGuidance().put("heavy", "Use high-density detail, intricate fillers, and rich ornamental finishing.");

        p.getFramingByArea().put("full hands", "Show only full hands (fingers through wrist) as requested. Keep entire full-hand region visible.");
        p.getFramingByArea().put("half hands", "Show only half hands (fingers through mid-palm) as requested. Do not expand to full hands.");
        p.getFramingByArea().put("back hand", "Show only the back hand area with clean focus on that region.");
        p.getFramingByArea().put("feet", "Show only feet area as requested; avoid unrelated body parts or scene props.");

        p.setPersonalizationStopWords(List.of(
                "very", "minimal", "minimalist", "mehndi", "mehandi", "mehidi", "design", "for", "with", "and",
                "engagement", "wedding", "bridal", "bride", "groom", "couple",
                "full", "half", "hands", "hand", "back", "simple", "medium", "heavy",
                "arabic", "floral", "traditional", "custom", "look", "pattern"
        ));

        p.setPersonalizationKeywords(List.of(
                "name", "initial", "engagement", "engagment", "wedding", "bride", "groom", "couple"
        ));

        return p;
    }

    public boolean isStructuredEnabled() {
        return structuredEnabled;
    }

    public void setStructuredEnabled(boolean structuredEnabled) {
        this.structuredEnabled = structuredEnabled;
    }

    public String getQualityProfile() {
        return qualityProfile;
    }

    public void setQualityProfile(String qualityProfile) {
        this.qualityProfile = qualityProfile;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getTaskLine() {
        return taskLine;
    }

    public void setTaskLine(String taskLine) {
        this.taskLine = taskLine;
    }

    public String getInstructionPriorityLine() {
        return instructionPriorityLine;
    }

    public void setInstructionPriorityLine(String instructionPriorityLine) {
        this.instructionPriorityLine = instructionPriorityLine;
    }

    public String getMotifsLine() {
        return motifsLine;
    }

    public void setMotifsLine(String motifsLine) {
        this.motifsLine = motifsLine;
    }

    public String getLineQualityLine() {
        return lineQualityLine;
    }

    public void setLineQualityLine(String lineQualityLine) {
        this.lineQualityLine = lineQualityLine;
    }

    public String getCompositionLine() {
        return compositionLine;
    }

    public void setCompositionLine(String compositionLine) {
        this.compositionLine = compositionLine;
    }

    public String getSceneScopeLine() {
        return sceneScopeLine;
    }

    public void setSceneScopeLine(String sceneScopeLine) {
        this.sceneScopeLine = sceneScopeLine;
    }

    public String getDefaultStyleGuidance() {
        return defaultStyleGuidance;
    }

    public void setDefaultStyleGuidance(String defaultStyleGuidance) {
        this.defaultStyleGuidance = defaultStyleGuidance;
    }

    public String getDefaultAreaGuidance() {
        return defaultAreaGuidance;
    }

    public void setDefaultAreaGuidance(String defaultAreaGuidance) {
        this.defaultAreaGuidance = defaultAreaGuidance;
    }

    public String getDefaultComplexityGuidance() {
        return defaultComplexityGuidance;
    }

    public void setDefaultComplexityGuidance(String defaultComplexityGuidance) {
        this.defaultComplexityGuidance = defaultComplexityGuidance;
    }

    public String getPersonalizationDefaultLine() {
        return personalizationDefaultLine;
    }

    public void setPersonalizationDefaultLine(String personalizationDefaultLine) {
        this.personalizationDefaultLine = personalizationDefaultLine;
    }

    public String getPersonalizationTemplate() {
        return personalizationTemplate;
    }

    public void setPersonalizationTemplate(String personalizationTemplate) {
        this.personalizationTemplate = personalizationTemplate;
    }

    public String getPersonalizationFallbackLine() {
        return personalizationFallbackLine;
    }

    public void setPersonalizationFallbackLine(String personalizationFallbackLine) {
        this.personalizationFallbackLine = personalizationFallbackLine;
    }

    public String getTextPolicyWithPersonalization() {
        return textPolicyWithPersonalization;
    }

    public void setTextPolicyWithPersonalization(String textPolicyWithPersonalization) {
        this.textPolicyWithPersonalization = textPolicyWithPersonalization;
    }

    public String getTextPolicyWithoutPersonalization() {
        return textPolicyWithoutPersonalization;
    }

    public void setTextPolicyWithoutPersonalization(String textPolicyWithoutPersonalization) {
        this.textPolicyWithoutPersonalization = textPolicyWithoutPersonalization;
    }

    public String getAvoidWithPersonalization() {
        return avoidWithPersonalization;
    }

    public void setAvoidWithPersonalization(String avoidWithPersonalization) {
        this.avoidWithPersonalization = avoidWithPersonalization;
    }

    public String getAvoidWithoutPersonalization() {
        return avoidWithoutPersonalization;
    }

    public void setAvoidWithoutPersonalization(String avoidWithoutPersonalization) {
        this.avoidWithoutPersonalization = avoidWithoutPersonalization;
    }

    public String getFramingDefault() {
        return framingDefault;
    }

    public void setFramingDefault(String framingDefault) {
        this.framingDefault = framingDefault;
    }

    public Map<String, String> getFramingByArea() {
        return framingByArea;
    }

    public void setFramingByArea(Map<String, String> framingByArea) {
        this.framingByArea = framingByArea;
    }

    public String getQualityFastLine() {
        return qualityFastLine;
    }

    public void setQualityFastLine(String qualityFastLine) {
        this.qualityFastLine = qualityFastLine;
    }

    public String getQualityBalancedLine() {
        return qualityBalancedLine;
    }

    public void setQualityBalancedLine(String qualityBalancedLine) {
        this.qualityBalancedLine = qualityBalancedLine;
    }

    public String getQualityPremiumLine() {
        return qualityPremiumLine;
    }

    public void setQualityPremiumLine(String qualityPremiumLine) {
        this.qualityPremiumLine = qualityPremiumLine;
    }

    public Map<String, String> getStyleGuidance() {
        return styleGuidance;
    }

    public void setStyleGuidance(Map<String, String> styleGuidance) {
        this.styleGuidance = styleGuidance;
    }

    public Map<String, String> getAreaGuidance() {
        return areaGuidance;
    }

    public void setAreaGuidance(Map<String, String> areaGuidance) {
        this.areaGuidance = areaGuidance;
    }

    public Map<String, String> getComplexityGuidance() {
        return complexityGuidance;
    }

    public void setComplexityGuidance(Map<String, String> complexityGuidance) {
        this.complexityGuidance = complexityGuidance;
    }

    public List<String> getPersonalizationStopWords() {
        return personalizationStopWords;
    }

    public void setPersonalizationStopWords(List<String> personalizationStopWords) {
        this.personalizationStopWords = personalizationStopWords;
    }

    public List<String> getPersonalizationKeywords() {
        return personalizationKeywords;
    }

    public void setPersonalizationKeywords(List<String> personalizationKeywords) {
        this.personalizationKeywords = personalizationKeywords;
    }
}
