package com.forwardos.orchestrator.model;

public enum ProcessingStep {
    UPLOAD_RECEIVED,
    OCR,
    CLASSIFICATION,
    EXTRACTION,
    TEMPLATE_MATCH,
    PDF_GENERATION,
    REVIEW,
    COMPLETED,
    FAILED
}
