package com.forwardos.orchestrator.analytics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AnalyticsRepository extends JpaRepository<AnalyticsRecord, Long> {
    List<AnalyticsRecord> findByTenantIdAndMetricDateBetweenOrderByMetricDate(UUID tenantId, LocalDate from, LocalDate to);
}
