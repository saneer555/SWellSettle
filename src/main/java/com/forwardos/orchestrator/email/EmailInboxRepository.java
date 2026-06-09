package com.forwardos.orchestrator.email;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmailInboxRepository extends JpaRepository<EmailInbox, Long> {
    List<EmailInbox> findByTenantId(UUID tenantId);
}
