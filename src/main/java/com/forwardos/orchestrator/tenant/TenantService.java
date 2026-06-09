package com.forwardos.orchestrator.tenant;

import com.forwardos.orchestrator.ai.AiTier;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class TenantService {
    private final TenantRepository repo;

    public TenantService(TenantRepository repo) { this.repo = repo; }

    public Optional<Tenant> getTenant(UUID id) { return repo.findById(id); }

    public Tenant createTenant(Tenant t) { return repo.save(t); }

    public AiTier getTier(UUID tenantId) {
        return repo.findById(tenantId).map(t -> {
            try { return AiTier.valueOf(t.getTier()); } catch (Exception e) { return AiTier.STARTER; }
        }).orElse(AiTier.STARTER);
    }
}
