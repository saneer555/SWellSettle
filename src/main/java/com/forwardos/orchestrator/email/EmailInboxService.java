package com.forwardos.orchestrator.email;

import com.forwardos.orchestrator.ai.SimpleTierGatekeeper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class EmailInboxService {
    private final EmailInboxRepository repo;
    private final SimpleTierGatekeeper tierGatekeeper;

    public EmailInboxService(EmailInboxRepository repo, SimpleTierGatekeeper tierGatekeeper) {
        this.repo = repo;
        this.tierGatekeeper = tierGatekeeper;
    }

    public List<EmailInbox> listByTenant(UUID tenantId) {
        return repo.findByTenantId(tenantId);
    }

    @Transactional
    public EmailInbox createInbox(UUID tenantId, String name, String host, Integer port, String username, String folder, Boolean useSsl) {
        // enforce tier: Starter allowed only 1 inbox
        String tier = tierGatekeeper.getTierForTenant(tenantId.toString());
        if ("Starter".equalsIgnoreCase(tier)) {
            long count = repo.findByTenantId(tenantId).size();
            if (count >= 1) throw new IllegalStateException("Starter tier allows only 1 inbox");
        }

        EmailInbox e = new EmailInbox();
        e.setTenantId(tenantId);
        e.setName(name);
        e.setHost(host);
        e.setPort(port != null ? port : 993);
        e.setUsername(username);
        e.setFolder(folder != null ? folder : "INBOX");
        e.setUseSsl(useSsl != null ? useSsl : true);
        e.setCreatedAt(OffsetDateTime.now());
        return repo.save(e);
    }
}
