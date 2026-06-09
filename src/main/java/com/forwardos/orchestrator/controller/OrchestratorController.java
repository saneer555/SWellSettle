package com.forwardos.orchestrator.controller;

import com.forwardos.orchestrator.config.RabbitConfig;
import com.forwardos.orchestrator.dto.ProcessMessage;
import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.model.ProcessingStep;
import com.forwardos.orchestrator.service.DocumentStateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Controller
public class OrchestratorController {
    private static final Logger log = LoggerFactory.getLogger(OrchestratorController.class);

    private final DocumentStateService service;
    private final RabbitTemplate rabbit;

    public OrchestratorController(DocumentStateService service, RabbitTemplate rabbit) {
        this.service = service; this.rabbit = rabbit;
    }

    // REST endpoints
    @PostMapping("/api/{tenantId}/documents")
    public ResponseEntity<?> upload(@PathVariable String tenantId, @RequestParam MultipartFile file) throws IOException {
        UUID tenant = UUID.fromString(tenantId);
        UUID docId = UUID.randomUUID();
        service.createInitial(tenant, docId);
        // In real system we'd store file; here we queue OCR
        rabbit.convertAndSend(RabbitConfig.PROCESSING_QUEUE, new ProcessMessage(tenant, docId, ProcessingStep.OCR.name()));
        return ResponseEntity.ok().body(docId.toString());
    }

    @GetMapping("/api/{tenantId}/documents/{documentId}")
    public ResponseEntity<?> getState(@PathVariable String tenantId, @PathVariable String documentId) {
        UUID doc = UUID.fromString(documentId);
        return service.get(doc)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/api/{tenantId}/documents/{documentId}/advance")
    public ResponseEntity<?> advance(@PathVariable String tenantId, @PathVariable String documentId, @RequestParam String step) {
        UUID doc = UUID.fromString(documentId);
        ProcessingStep next = ProcessingStep.valueOf(step);
        service.advanceStep(doc, next);
        rabbit.convertAndSend(RabbitConfig.PROCESSING_QUEUE, new ProcessMessage(UUID.fromString(tenantId), doc, next.name()));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/{tenantId}/documents/{documentId}/retry")
    public ResponseEntity<?> retry(@PathVariable String tenantId, @PathVariable String documentId) {
        UUID doc = UUID.fromString(documentId);
        service.advanceStep(doc, ProcessingStep.UPLOAD_RECEIVED);
        rabbit.convertAndSend(RabbitConfig.PROCESSING_QUEUE, new ProcessMessage(UUID.fromString(tenantId), doc, ProcessingStep.OCR.name()));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/api/{tenantId}/documents")
    public ResponseEntity<List<DocumentProcessingState>> list(@PathVariable String tenantId) {
        UUID tenant = UUID.fromString(tenantId);
        return ResponseEntity.ok(service.listByTenant(tenant));
    }

    @PostMapping("/api/{tenantId}/documents/{documentId}/cancel")
    public ResponseEntity<?> cancel(@PathVariable String tenantId, @PathVariable String documentId) {
        UUID doc = UUID.fromString(documentId);
        service.advanceStep(doc, ProcessingStep.FAILED);
        return ResponseEntity.ok().build();
    }

    // Web UI
    @GetMapping("/")
    public String home() { return "redirect:/dashboard"; }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("tenantId", "00000000-0000-0000-0000-000000000001");
        return "dashboard";
    }

    @PostMapping("/upload")
    public String uploadUi(@RequestParam String tenantId, @RequestParam MultipartFile file, Model model) throws IOException {
        String tid = StringUtils.hasText(tenantId) ? tenantId : "00000000-0000-0000-0000-000000000001";
        ResponseEntity<?> resp = upload(tid, file);
        model.addAttribute("uploadedId", resp.getBody());
        model.addAttribute("tenantId", tid);
        return "dashboard";
    }

    @GetMapping("/api/public/status/{documentId}")
    @ResponseBody
    public ResponseEntity<?> publicStatus(@PathVariable String documentId) {
        return getState("", documentId);
    }
}
