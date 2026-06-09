package com.forwardos.orchestrator.ai;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class OpenAIServiceImpl implements OpenAIService {
    private final SimpleTierGatekeeper gatekeeper;

    public OpenAIServiceImpl(SimpleTierGatekeeper gatekeeper) {
        this.gatekeeper = gatekeeper;
    }

    @Override
    public AIResult extractFields(UUID tenantId, UUID documentId, String text) {
        // Simulated structured extraction with confidence influenced by tier
        double base = 0.85;
        if (tenantId != null) {
            var tier = gatekeeper.getTier(tenantId);
            if (tier == AiTier.STARTER) base = 0.92;
            else if (tier == AiTier.GROWTH) base = 0.88;
        }
        Map<String,Object> fields = new HashMap<>();
        fields.put("invoiceNumber", "INV-12345");
        fields.put("total", "123.45");
        fields.put("vendor", "ACME Inc");
        return new AIResult(fields, base);
    }

    @Override
    public String handleException(UUID tenantId, UUID documentId, String error, String mode) {
        // Return a helpful suggestion string (simulated)
        return "Suggestion: check attachment encoding and retry OCR; error=" + error;
    }
}
package com.forwardos.orchestrator.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class OpenAIServiceImpl implements OpenAIService {
    private static final Logger log = LoggerFactory.getLogger(OpenAIServiceImpl.class);

    private final SimpleTierGatekeeper gatekeeper;

    public OpenAIServiceImpl(SimpleTierGatekeeper gatekeeper) {
        this.gatekeeper = gatekeeper;
    }

    @Override
    public AIResult classifyDocument(UUID tenantId, UUID documentId, String text) {
        AiTier tier = gatekeeper.getTier(tenantId);
        log.info("Classifying document {} for tenant {} using tier {}", documentId, tenantId, tier);

        // Prompt structure (kept real) — used when calling real LLMs
        String prompt = "Classify the document into one of: BILL_OF_LADING, INVOICE, POD, OTHER. Provide confidence scores and reasons.";

        // Simulated response
        AIResult r = new AIResult();
        r.setClassifications(new String[]{"INVOICE"});
        r.setConfidence(0.92);
        r.setTemplate("invoice_standard_v1");
        Map<String,Object> fields = new LinkedHashMap<>();
        fields.put("doc_type", "INVOICE");
        r.setExtractedFields(fields);
        return r;
    }

    @Override
    public AIResult extractFields(UUID tenantId, UUID documentId, String text) {
        AiTier tier = gatekeeper.getTier(tenantId);
        log.info("Extracting fields for document {} tenant {} using tier {}", documentId, tenantId, tier);

        // Keep full prompt templates here for audit and future real calls.
        String extractionPrompt = "Extract named fields as JSON. Provide confidence for each field. Map to canonical schema.";

        // Routing illustration (Starter uses GPT-4o-mini + Tesseract; Growth uses Google Document AI fallback)
        if (tier == AiTier.STARTER) {
            log.debug("Routing to GPT-4o-mini simulation (Starter)");
            // Simulate extraction
            AIResult r = new AIResult();
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("invoice_number", "INV-1001");
            m.put("amount", "1234.56");
            r.setExtractedFields(m);
            r.setConfidence(0.86);
            r.setTemplate("invoice_standard_v1");
            return r;
        } else {
            log.debug("Routing to Google Document AI simulation (Growth)");
            AIResult r = new AIResult();
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("invoice_number", "INV-2002");
            m.put("amount", "2345.67");
            r.setExtractedFields(m);
            r.setConfidence(0.95);
            r.setTemplate("invoice_enterprise_v2");
            return r;
        }
    }

    @Override
    public String buildTemplate(UUID tenantId, UUID documentId, AIResult extraction) {
        // Provide prompt used to build template
        String prompt = "Given extracted fields, propose a template mapping and example output.";
        log.info("Building template for {} => templateId={}", documentId, extraction.getTemplate());
        return extraction.getTemplate();
    }

    @Override
    public String handleException(UUID tenantId, UUID documentId, String error, String context) {
        // Return human-friendly suggestion for the error
        log.warn("Handling exception for {}: {}", documentId, error);
        return "Suggested action: retry OCR and extraction. If persists, escalate to manual review.";
    }
}
