package com.forwardos.orchestrator.email;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailIngestionLogRepository extends JpaRepository<EmailIngestionLog, Long> {
    Optional<EmailIngestionLog> findByMessageId(String messageId);
}
