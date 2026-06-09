package com.forwardos.orchestrator.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.model.ProcessingStep;
import com.forwardos.orchestrator.repository.DocumentProcessingStateRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class DocumentStateService {

    private final DocumentProcessingStateRepository repo;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private com.forwardos.orchestrator.ai.SimpleTierGatekeeper simpleTierGatekeeper;

    public DocumentStateService(DocumentProcessingStateRepository repo) {
        this.repo = repo;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSimpleTierGatekeeper(com.forwardos.orchestrator.ai.SimpleTierGatekeeper simpleTierGatekeeper) {
        this.simpleTierGatekeeper = simpleTierGatekeeper;
    }

    @Transactional
    public DocumentProcessingState createInitial(UUID tenantId, UUID documentId) {
        DocumentProcessingState s = new DocumentProcessingState();
        s.setDocumentId(documentId);
        s.setTenantId(tenantId);
        s.setProcessingStep(ProcessingStep.UPLOAD_RECEIVED);
        s.setCreatedAt(OffsetDateTime.now());
        s.setUpdatedAt(OffsetDateTime.now());
        s.setVersion(0L);
        return repo.save(s);
    }

    @Transactional
    public DocumentProcessingState updateExtractedData(UUID tenantId, UUID documentId, Object extractedData, Double confidence) {
        for (int i = 0; i < 5; i++) {
            Optional<DocumentProcessingState> maybe = repo.findById(documentId);
            if (maybe.isEmpty()) throw new IllegalArgumentException("Document not found");
            DocumentProcessingState current = maybe.get();
            try {
                String json = objectMapper.writeValueAsString(extractedData);
                current.setExtractedData(json);
                current.setConfidenceScore(confidence);
                // Route to review if confidence below threshold depending on tenant tier
                double threshold = 0.9; // default
                if (simpleTierGatekeeper != null) {
                    var tier = simpleTierGatekeeper.getTier(tenantId);
                    if (tier == com.forwardos.orchestrator.ai.AiTier.STARTER) threshold = 0.9;
                    else threshold = 0.8;
                }
                if (confidence == null || confidence < threshold) {
                    current.setProcessingStep(ProcessingStep.REVIEW);
                } else {
                    current.setProcessingStep(ProcessingStep.TEMPLATE_MATCH);
                }
                current.setUpdatedAt(OffsetDateTime.now());
                return repo.save(current);
            } catch (OptimisticLockingFailureException | com.fasterxml.jackson.core.JsonProcessingException e) {
                // retry
            }
        }
        throw new OptimisticLockingFailureException("Failed to update after retries");
    }

    @Transactional
    public DocumentProcessingState advanceStep(UUID documentId, ProcessingStep next) {
        for (int i = 0; i < 5; i++) {
            Optional<DocumentProcessingState> maybe = repo.findById(documentId);
            if (maybe.isEmpty()) throw new IllegalArgumentException("Document not found");
            DocumentProcessingState current = maybe.get();
            try {
                current.setProcessingStep(next);
                current.setUpdatedAt(OffsetDateTime.now());
                return repo.save(current);
            } catch (OptimisticLockingFailureException e) {
                // retry
            }
        }
        throw new OptimisticLockingFailureException("Failed to advance after retries");
    }

    @Transactional
    public DocumentProcessingState recordGenerated(UUID documentId, String filePath) {
        for (int i = 0; i < 5; i++) {
            Optional<DocumentProcessingState> maybe = repo.findById(documentId);
            if (maybe.isEmpty()) throw new IllegalArgumentException("Document not found");
            DocumentProcessingState current = maybe.get();
            try {
                current.setGeneratedFilePath(filePath);
                current.setGeneratedAt(OffsetDateTime.now());
                current.setProcessingStep(ProcessingStep.COMPLETED);
                current.setUpdatedAt(OffsetDateTime.now());
                return repo.save(current);
            } catch (OptimisticLockingFailureException e) {
                // retry
            }
        }
        throw new OptimisticLockingFailureException("Failed to record generated file after retries");
    }

    @Transactional
    public DocumentProcessingState recordFailure(UUID documentId, String error) {
        for (int i = 0; i < 5; i++) {
            Optional<DocumentProcessingState> maybe = repo.findById(documentId);
            if (maybe.isEmpty()) throw new IllegalArgumentException("Document not found");
            DocumentProcessingState current = maybe.get();
            try {
                current.setAttempts(current.getAttempts() + 1);
                String existing = current.getLastError() == null ? "" : current.getLastError() + " | ";
                current.setLastError(existing + error);
                current.setProcessingStep(ProcessingStep.FAILED);
                current.setUpdatedAt(OffsetDateTime.now());
                // try to append AI suggestion
                try {
                    String suggestion = null;
                    if (simpleTierGatekeeper != null) {
                        // we don't have tenantId here; call AI with null tenant as fallback
                        suggestion = new com.forwardos.orchestrator.ai.OpenAIServiceImpl(simpleTierGatekeeper).handleException(null, documentId, error, "automatic");
                    }
                    if (suggestion != null) current.setLastError(current.getLastError() + " | suggestion: " + suggestion);
                } catch (Exception ignored) {}
                return repo.save(current);
            } catch (OptimisticLockingFailureException e) {
                // retry
            }
        }
        throw new OptimisticLockingFailureException("Failed to record failure after retries");
    }

    @Transactional(readOnly = true)
    public Optional<DocumentProcessingState> get(UUID documentId) {
        return repo.findById(documentId);
    }

    @Transactional(readOnly = true)
    public List<DocumentProcessingState> listByTenant(UUID tenantId) {
        return repo.findByTenantId(tenantId);
    }
}
