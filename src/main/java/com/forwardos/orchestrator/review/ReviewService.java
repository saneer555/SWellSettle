package com.forwardos.orchestrator.review;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.model.ProcessingStep;
import com.forwardos.orchestrator.repository.DocumentProcessingStateRepository;
import com.forwardos.orchestrator.worker.ProcessMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReviewService {
    private final DocumentProcessingStateRepository repo;
    private final com.forwardos.orchestrator.service.DocumentStateService documentStateService;
    private final RabbitTemplate rabbitTemplate;

    public ReviewService(DocumentProcessingStateRepository repo,
                         com.forwardos.orchestrator.service.DocumentStateService documentStateService,
                         RabbitTemplate rabbitTemplate) {
        this.repo = repo;
        this.documentStateService = documentStateService;
        this.rabbitTemplate = rabbitTemplate;
    }

    public List<DocumentProcessingState> listReviewQueue(UUID tenantId) {
        return repo.findByTenantId(tenantId).stream()
                .filter(s -> s.getProcessingStep() == ProcessingStep.REVIEW)
                .collect(Collectors.toList());
    }

    @Transactional
    public void approve(UUID tenantId, UUID documentId) {
        // advance to TEMPLATE_MATCH and enqueue processing message
        documentStateService.advanceStep(documentId, ProcessingStep.TEMPLATE_MATCH);
        ProcessMessage msg = new ProcessMessage();
        msg.setTenantId(tenantId);
        msg.setDocumentId(documentId);
        // filePath left blank; worker will handle using stored state if needed
        rabbitTemplate.convertAndSend("processing-steps", msg);
    }

    @Transactional
    public void reject(UUID documentId, String reason) {
        documentStateService.recordFailure(documentId, "Rejected: " + reason);
    }
}
package com.forwardos.orchestrator.review;

import com.forwardos.orchestrator.ai.OpenAIService;
import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.model.ProcessingStep;
import com.forwardos.orchestrator.repository.DocumentProcessingStateRepository;
import com.forwardos.orchestrator.service.DocumentStateService;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReviewService {
    private final DocumentProcessingStateRepository repo;
    private final DocumentStateService stateService;
    private final OpenAIService openAIService;
    private final RabbitTemplate rabbitTemplate;

    public ReviewService(DocumentProcessingStateRepository repo, DocumentStateService stateService, OpenAIService openAIService, RabbitTemplate rabbitTemplate) {
        this.repo = repo;
        this.stateService = stateService;
        this.openAIService = openAIService;
        this.rabbitTemplate = rabbitTemplate;
    }

    public List<DocumentProcessingState> listReviewQueue(UUID tenantId) {
        return repo.findByTenantId(tenantId).stream().filter(s -> s.getProcessingStep() == ProcessingStep.REVIEW).collect(Collectors.toList());
    }

    public void approve(UUID tenantId, UUID documentId) {
        // single-step approval: route to PDF generation and enqueue
        stateService.advanceStep(documentId, ProcessingStep.PDF_GENERATION);
        rabbitTemplate.convertAndSend("processing-steps", new com.forwardos.orchestrator.dto.ProcessMessage(tenantId, documentId, ProcessingStep.PDF_GENERATION.name()));
    }

    public void reject(UUID tenantId, UUID documentId, String reason) {
        // mark failed and add AI suggestion
        String suggestion = openAIService.handleException(tenantId, documentId, reason, "rejected by reviewer");
        stateService.recordFailure(documentId, reason + "; suggestion: " + suggestion);
    }
}
