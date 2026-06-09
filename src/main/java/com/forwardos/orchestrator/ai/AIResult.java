package com.forwardos.orchestrator.ai;

import java.util.Map;

public class AIResult {
    private final Map<String, Object> extracted;
    private final Double confidence;

    public AIResult(Map<String, Object> extracted, Double confidence) {
        this.extracted = extracted;
        this.confidence = confidence;
    }

    public Map<String, Object> getExtracted() { return extracted; }
    public Double getConfidence() { return confidence; }
}
package com.forwardos.orchestrator.ai;

import java.util.Map;

public class AIResult {
    private Map<String, Object> extractedFields;
    private double confidence;
    private String template;
    private String[] classifications;

    public AIResult() {}

    public Map<String, Object> getExtractedFields() { return extractedFields; }
    public void setExtractedFields(Map<String, Object> extractedFields) { this.extractedFields = extractedFields; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getTemplate() { return template; }
    public void setTemplate(String template) { this.template = template; }
    public String[] getClassifications() { return classifications; }
    public void setClassifications(String[] classifications) { this.classifications = classifications; }
}
