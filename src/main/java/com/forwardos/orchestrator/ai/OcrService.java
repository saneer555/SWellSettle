package com.forwardos.orchestrator.ai;

import java.nio.file.Path;

public interface OcrService {
    String extractText(Path file);
}
package com.forwardos.orchestrator.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class OcrService {
    private static final Logger log = LoggerFactory.getLogger(OcrService.class);

    public String extractText(UUID documentId) {
        // In sprint/demo mode we simulate OCR. In production integrate Tesseract or OCR provider.
        log.info("Simulated OCR for document {}", documentId);
        return "Simulated OCR text for document " + documentId;
    }
}
