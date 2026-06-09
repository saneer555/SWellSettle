package com.forwardos.orchestrator.template;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TemplateService {
    private final TemplateRepository repo;
    private final ObjectMapper mapper = new ObjectMapper();

    public TemplateService(TemplateRepository repo) {
        this.repo = repo;
    }

    public Template chooseTemplate(UUID tenantId, Map<String,Object> extractedData) {
        // simple matching: if invoiceNumber exists, pick invoice_standard_v1
        if (extractedData != null && extractedData.containsKey("invoiceNumber")) {
            Template t = repo.findByName("invoice_standard_v1");
            if (t!=null) return t;
        }
        // fallback to first global template
        List<Template> list = repo.findByTenantIdOrIsGlobalTrue(tenantId);
        return list.isEmpty() ? null : list.get(0);
    }

    public Template getTemplateByName(String name) { return repo.findByName(name); }

    public Template persistTemplate(Template t) { return repo.save(t); }
}
package com.forwardos.orchestrator.template;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.forwardos.orchestrator.model.DocumentProcessingState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TemplateService {
    private static final Logger log = LoggerFactory.getLogger(TemplateService.class);

    private final TemplateRepository repo;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TemplateService(TemplateRepository repo) { this.repo = repo; }

    public Optional<Template> matchTemplate(UUID tenantId, DocumentProcessingState state) {
        try {
            String extracted = state.getExtractedData();
            if (extracted == null) {
                return Optional.ofNullable(repo.findByIsDefaultTrue());
            }
            JsonNode root = objectMapper.readTree(extracted);
            String docType = root.has("doc_type") ? root.get("doc_type").asText() : (root.has("document_type") ? root.get("document_type").asText() : null);
            String lane = root.has("lane") ? root.get("lane").asText() : null;
            String carrier = root.has("carrier") ? root.get("carrier").asText() : null;

            if (docType == null) {
                return Optional.ofNullable(repo.findByIsDefaultTrue());
            }

            // Try exact lane+carrier+doc
            if (lane != null && carrier != null) {
                List<Template> list = repo.findByLaneAndCarrierAndDocumentType(lane, carrier, docType);
                if (!list.isEmpty()) return Optional.of(list.get(0));
            }
            // lane + doc
            if (lane != null) {
                List<Template> list = repo.findByLaneAndDocumentType(lane, docType);
                if (!list.isEmpty()) return Optional.of(list.get(0));
            }
            // carrier + doc
            if (carrier != null) {
                List<Template> list = repo.findByCarrierAndDocumentType(carrier, docType);
                if (!list.isEmpty()) return Optional.of(list.get(0));
            }
            // document type general
            List<Template> list = repo.findByDocumentType(docType);
            if (!list.isEmpty()) return Optional.of(list.get(0));

            return Optional.ofNullable(repo.findByIsDefaultTrue());
        } catch (Exception e) {
            log.warn("Template matching failed: {}", e.getMessage());
            return Optional.ofNullable(repo.findByIsDefaultTrue());
        }
    }
}
