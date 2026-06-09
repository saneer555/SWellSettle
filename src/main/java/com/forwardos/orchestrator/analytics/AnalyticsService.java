package com.forwardos.orchestrator.analytics;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.model.ProcessingStep;
import com.forwardos.orchestrator.repository.DocumentProcessingStateRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AnalyticsService {
    private final AnalyticsRepository analyticsRepo;
    private final DocumentProcessingStateRepository docRepo;

    public AnalyticsService(AnalyticsRepository analyticsRepo, DocumentProcessingStateRepository docRepo) {
        this.analyticsRepo = analyticsRepo;
        this.docRepo = docRepo;
    }

    @Transactional
    @Scheduled(cron = "0 0 2 * * *") // run nightly at 02:00
    public void nightlyAggregateAllTenants() {
        // For demo, aggregate across all tenants present in document_processing_state
        List<UUID> tenants = docRepo.findAll().stream().map(DocumentProcessingState::getTenantId).distinct().toList();
        for (UUID t : tenants) {
            aggregateForTenant(t);
        }
    }

    @Transactional
    public void aggregateForTenant(UUID tenantId) {
        LocalDate date = LocalDate.now().minusDays(1); // aggregate previous day
        OffsetDateTime start = date.atStartOfDay().atOffset(OffsetDateTime.now().getOffset());
        OffsetDateTime end = date.plusDays(1).atStartOfDay().atOffset(OffsetDateTime.now().getOffset());

        int processed = (int) docRepo.findAll().stream().filter(d -> d.getTenantId().equals(tenantId) && d.getCreatedAt().isBefore(end) && (d.getProcessingStep() == ProcessingStep.COMPLETED)).filter(d -> d.getCreatedAt().isAfter(start)).count();
        int review = (int) docRepo.findAll().stream().filter(d -> d.getTenantId().equals(tenantId) && d.getProcessingStep() == ProcessingStep.REVIEW).count();
        int failed = (int) docRepo.findAll().stream().filter(d -> d.getTenantId().equals(tenantId) && d.getProcessingStep() == ProcessingStep.FAILED).count();

        AnalyticsRecord r = new AnalyticsRecord();
        r.setTenantId(tenantId);
        r.setMetricDate(date);
        r.setProcessedCount(processed);
        r.setReviewCount(review);
        r.setFailedCount(failed);
        r.setCreatedAt(OffsetDateTime.now());
        analyticsRepo.save(r);
    }

    public List<AnalyticsRecord> getLastDays(UUID tenantId, int days) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(days - 1);
        return analyticsRepo.findByTenantIdAndMetricDateBetweenOrderByMetricDate(tenantId, from, to);
    }
}
