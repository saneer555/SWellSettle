package com.forwardos.orchestrator.dto;

import java.util.UUID;

public class ProcessMessage {
    private UUID tenantId;
    private UUID documentId;
    private String step;

    public ProcessMessage() {}
    public ProcessMessage(UUID tenantId, UUID documentId, String step) {
        this.tenantId = tenantId; this.documentId = documentId; this.step = step;
    }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }
    public String getStep() { return step; }
    public void setStep(String step) { this.step = step; }
}
