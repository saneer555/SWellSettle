package com.forwardos.orchestrator.share;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.service.DocumentStateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class ShareLinkService {
    private final ShareLinkRepository repo;
    private final DocumentStateService documentStateService;

    public ShareLinkService(ShareLinkRepository repo, DocumentStateService documentStateService) {
        this.repo = repo;
        this.documentStateService = documentStateService;
    }

    @Transactional
    public ShareLink create(UUID tenantId, UUID documentId, int daysValid, int maxDownloads) {
        ShareLink s = new ShareLink();
        s.setToken(genToken());
        s.setTenantId(tenantId);
        s.setDocumentId(documentId);
        s.setCreatedAt(OffsetDateTime.now());
        s.setExpiresAt(daysValid>0 ? OffsetDateTime.now().plusDays(daysValid) : null);
        s.setMaxDownloads(maxDownloads);
        s.setDownloads(0);
        return repo.save(s);
    }

    public Optional<ShareLink> findByToken(String token) {
        return repo.findByToken(token);
    }

    @Transactional
    public boolean recordDownload(ShareLink link) {
        if (link.getExpiresAt() != null && link.getExpiresAt().isBefore(OffsetDateTime.now())) return false;
        if (link.getMaxDownloads() != null && link.getMaxDownloads() > 0 && link.getDownloads() >= link.getMaxDownloads()) return false;
        link.setDownloads(link.getDownloads()+1);
        repo.save(link);
        return true;
    }

    public Optional<DocumentProcessingState> getDocumentState(UUID documentId) { return documentStateService.get(documentId); }

    private String genToken() {
        return UUID.randomUUID().toString().replaceAll("-","").substring(0,24);
    }
}
package com.forwardos.orchestrator.share;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Service
public class ShareLinkService {
    private final ShareLinkRepository repo;
    private final SecureRandom rnd = new SecureRandom();

    public ShareLinkService(ShareLinkRepository repo) { this.repo = repo; }

    public ShareLink create(UUID tenantId, UUID documentId, int daysValid, int maxDownloads) {
        ShareLink s = new ShareLink();
        s.setTenantId(tenantId);
        s.setDocumentId(documentId);
        s.setCreatedAt(OffsetDateTime.now());
        s.setExpiresAt(daysValid <= 0 ? null : OffsetDateTime.now().plusDays(daysValid));
        s.setMaxDownloads(maxDownloads <= 0 ? 1 : maxDownloads);
        s.setDownloads(0);
        s.setToken(generateToken());
        return repo.save(s);
    }

    private String generateToken() {
        byte[] b = new byte[24];
        rnd.nextBytes(b);
        String t = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        return t;
    }

    public Optional<ShareLink> findByToken(String token) { return repo.findByToken(token); }

    public ShareLink incrementDownload(ShareLink s) {
        s.setDownloads(s.getDownloads() + 1);
        return repo.save(s);
    }
}
