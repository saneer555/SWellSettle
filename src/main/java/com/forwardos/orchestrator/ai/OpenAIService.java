package com.forwardos.orchestrator.ai;

import java.util.UUID;

public interface OpenAIService {
    AIResult extractFields(UUID tenantId, UUID documentId, String text);
    String handleException(UUID tenantId, UUID documentId, String error, String mode);
}
package com.forwardos.orchestrator.ai;

import java.util.UUID;

public interface OpenAIService {
    AIResult classifyDocument(UUID tenantId, UUID documentId, String text);
    AIResult extractFields(UUID tenantId, UUID documentId, String text);
    String buildTemplate(UUID tenantId, UUID documentId, AIResult extraction);
    String handleException(UUID tenantId, UUID documentId, String error, String context);
}
