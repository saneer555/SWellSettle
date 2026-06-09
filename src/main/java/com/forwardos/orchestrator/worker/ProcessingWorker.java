package com.forwardos.orchestrator.worker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.forwardos.orchestrator.ai.AIResult;
import com.forwardos.orchestrator.ai.OpenAIService;
import com.forwardos.orchestrator.ai.OcrService;
import com.forwardos.orchestrator.ai.SimpleTierGatekeeper;
import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.model.ProcessingStep;
import com.forwardos.orchestrator.service.DocumentStateService;
import com.forwardos.orchestrator.template.JasperService;
import com.forwardos.orchestrator.template.TemplateService;
import com.forwardos.orchestrator.template.WatermarkService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class ProcessingWorker {
    private static final Logger log = LoggerFactory.getLogger(ProcessingWorker.class);

    private final OcrService ocrService;
    private final OpenAIService aiService;
    private final DocumentStateService documentStateService;
    private final TemplateService templateService;
    private final JasperService jasperService;
    private final WatermarkService watermarkService;
    private final SimpleTierGatekeeper tierGatekeeper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ProcessingWorker(OcrService ocrService,
                            OpenAIService aiService,
                            DocumentStateService documentStateService,
                            TemplateService templateService,
                            JasperService jasperService,
                            WatermarkService watermarkService,
                            SimpleTierGatekeeper tierGatekeeper) {
        this.ocrService = ocrService;
        this.aiService = aiService;
        this.documentStateService = documentStateService;
        this.templateService = templateService;
        this.jasperService = jasperService;
        this.watermarkService = watermarkService;
        this.tierGatekeeper = tierGatekeeper;
    }

    @RabbitListener(queues = "processing-steps")
    public void handle(ProcessMessage msg) {
        UUID docId = msg.getDocumentId();
        log.info("Worker received process message for {}", docId);
        try {
            // Run OCR
            Path file = Path.of(msg.getFilePath()==null?"":msg.getFilePath());
            String text = ocrService.extractText(file);
            AIResult ai = aiService.extractFields(msg.getTenantId(), docId, text);
            documentStateService.updateExtractedData(msg.getTenantId(), docId, ai.getExtracted(), ai.getConfidence());

            // choose template
            Optional<DocumentProcessingState> stateOpt = documentStateService.get(docId);
            if (stateOpt.isEmpty()) {
                log.warn("No state for {}", docId);
                return;
            }
            DocumentProcessingState state = stateOpt.get();
            Map<String,Object> extracted = state.getExtractedData() == null ? ai.getExtracted() : objectMapper.readValue(state.getExtractedData(), Map.class);
            var template = templateService.chooseTemplate(msg.getTenantId(), extracted);
            if (template == null) {
                documentStateService.recordFailure(docId, "No template matched");
                return;
            }

            // render PDF
            var out = jasperService.renderPdf(template.getJrxml(), extracted, docId);

            // watermark for Starter
            if (tierGatekeeper.getTier(msg.getTenantId()) == com.forwardos.orchestrator.ai.AiTier.STARTER) {
                watermarkService.applyWatermark(out, "DRAFT - Starter");
            }

            documentStateService.recordGenerated(docId, out.toString());
        } catch (Exception e) {
            log.error("Processing worker failure", e);
            try { documentStateService.recordFailure(docId, e.getMessage()); } catch (Exception ex) { log.debug("Failed to record failure", ex); }
        }
    }
}
