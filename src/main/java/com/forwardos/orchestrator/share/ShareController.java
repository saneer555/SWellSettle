package com.forwardos.orchestrator.share;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.service.DocumentStateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@Controller
public class ShareController {
    private static final Logger log = LoggerFactory.getLogger(ShareController.class);

    private final ShareLinkService shareLinkService;

    public ShareController(ShareLinkService shareLinkService) {
        this.shareLinkService = shareLinkService;
    }

    @GetMapping("/s/{token}")
    public String view(@PathVariable String token, Model model) {
        Optional<ShareLink> maybe = shareLinkService.findByToken(token);
        if (maybe.isEmpty()) return "share_not_found";
        ShareLink link = maybe.get();
        if (link.getExpiresAt() != null && link.getExpiresAt().isBefore(java.time.OffsetDateTime.now())) return "share_expired";
        model.addAttribute("token", token);
        model.addAttribute("documentId", link.getDocumentId().toString());
        return "share";
    }

    @GetMapping("/s/{token}/download")
    public ResponseEntity<?> download(@PathVariable String token) {
        Optional<ShareLink> maybe = shareLinkService.findByToken(token);
        if (maybe.isEmpty()) return ResponseEntity.notFound().build();
        ShareLink link = maybe.get();
        if (link.getExpiresAt() != null && link.getExpiresAt().isBefore(java.time.OffsetDateTime.now())) return ResponseEntity.status(410).body("expired");
        Optional<DocumentProcessingState> state = shareLinkService.getDocumentState(link.getDocumentId());
        if (state.isEmpty() || state.get().getGeneratedFilePath() == null) return ResponseEntity.badRequest().body("not_ready");
        Path p = Path.of(state.get().getGeneratedFilePath());
        if (!Files.exists(p)) return ResponseEntity.notFound().build();
        if (!shareLinkService.recordDownload(link)) return ResponseEntity.status(429).body("download limit reached");
        try {
            InputStreamResource resource = new InputStreamResource(new FileInputStream(p.toFile()));
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + p.getFileName().toString() + "\"")
                    .contentLength(Files.size(p))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(resource);
        } catch (Exception e) {
            log.error("Failed streaming file", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
package com.forwardos.orchestrator.share;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.service.DocumentStateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.FileInputStream;
import java.nio.file.Path;
import java.util.Optional;

@Controller
public class ShareController {
    private static final Logger log = LoggerFactory.getLogger(ShareController.class);

    private final ShareLinkService shareLinkService;
    private final DocumentStateService stateService;

    public ShareController(ShareLinkService shareLinkService, DocumentStateService stateService) {
        this.shareLinkService = shareLinkService;
        this.stateService = stateService;
    }

    @GetMapping("/s/{token}")
    public String viewShare(@PathVariable String token, Model model) {
        Optional<ShareLink> maybe = shareLinkService.findByToken(token);
        if (maybe.isEmpty()) return "share_not_found";
        ShareLink s = maybe.get();
        if (s.getExpiresAt() != null && s.getExpiresAt().isBefore(java.time.OffsetDateTime.now())) return "share_expired";
        Optional<DocumentProcessingState> state = stateService.get(s.getDocumentId());
        model.addAttribute("share", s);
        model.addAttribute("state", state.orElse(null));
        return "share";
    }

    @GetMapping("/s/{token}/download")
    public ResponseEntity<?> download(@PathVariable String token) {
        Optional<ShareLink> maybe = shareLinkService.findByToken(token);
        if (maybe.isEmpty()) return ResponseEntity.notFound().build();
        ShareLink s = maybe.get();
        if (s.getExpiresAt() != null && s.getExpiresAt().isBefore(java.time.OffsetDateTime.now())) return ResponseEntity.status(410).build();
        Optional<DocumentProcessingState> stateOpt = stateService.get(s.getDocumentId());
        if (stateOpt.isEmpty() || stateOpt.get().getGeneratedFilePath() == null) return ResponseEntity.notFound().build();
        try {
            Path p = Path.of(stateOpt.get().getGeneratedFilePath());
            InputStreamResource res = new InputStreamResource(new FileInputStream(p.toFile()));
            shareLinkService.incrementDownload(s);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=generated-" + s.getDocumentId() + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(res);
        } catch (Exception e) {
            log.warn("Failed to serve file: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
}
