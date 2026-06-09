package com.forwardos.orchestrator.repository;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentProcessingStateRepository extends JpaRepository<DocumentProcessingState, UUID> {
    List<DocumentProcessingState> findByTenantId(UUID tenantId);

    @Query(value = "SELECT * FROM document_processing_state WHERE tenant_id = :tenantId AND (extracted_data::text ILIKE CONCAT('%', :term, '%') OR document_id::text ILIKE CONCAT('%', :term, '%'))",
            nativeQuery = true)
    List<DocumentProcessingState> searchByTenantAndTerm(@Param("tenantId") UUID tenantId, @Param("term") String term);
}
