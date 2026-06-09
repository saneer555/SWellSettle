package com.forwardos.orchestrator.worker;

import java.util.UUID;

public class ProcessMessage {
    private UUID tenantId;
    private UUID documentId;
    private String filePath;

    public ProcessMessage() {}

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
}
