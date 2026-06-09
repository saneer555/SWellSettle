package com.forwardos.orchestrator.ai;

import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class SimulatedOcrService implements OcrService {
    @Override
    public String extractText(Path file) {
        try {
            if (Files.exists(file)) return new String(Files.readAllBytes(file));
        } catch (Exception ignored) {}
        // fallback simulated text
        return "Simulated OCR text: invoice number INV-12345, total 123.45";
    }
}
