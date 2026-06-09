package com.forwardos.orchestrator.ai;

import com.forwardos.orchestrator.tenant.TenantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SimpleTierGatekeeper {
    // In-memory map for demo fallback
    private final Map<String, AiTier> tiers = new ConcurrentHashMap<>();

    @Autowired(required = false)
    private TenantRepository tenantRepository;

    public SimpleTierGatekeeper() {}

    public AiTier getTier(UUID tenantId) {
        if (tenantId == null) return AiTier.STARTER;
        if (tenantRepository != null) {
            try {
                Optional<com.forwardos.orchestrator.tenant.Tenant> t = tenantRepository.findById(tenantId);
                if (t.isPresent()) {
                    try { return AiTier.valueOf(t.get().getTier()); } catch (Exception e) { return AiTier.STARTER; }
                }
            } catch (Exception ignored) {}
        }
        return tiers.getOrDefault(tenantId.toString(), AiTier.STARTER);
    }

    public String getTierForTenant(String tenantId) {
        try { return getTier(UUID.fromString(tenantId)).name(); } catch (Exception e) { return AiTier.STARTER.name(); }
    }

    public void setTier(String tenantId, AiTier tier) { tiers.put(tenantId, tier); }
}
