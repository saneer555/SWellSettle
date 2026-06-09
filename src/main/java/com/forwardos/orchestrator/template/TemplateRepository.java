package com.forwardos.orchestrator.template;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TemplateRepository extends JpaRepository<Template, UUID> {
    List<Template> findByTenantIdOrIsGlobalTrue(UUID tenantId);
    Template findByName(String name);
}
package com.forwardos.orchestrator.template;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TemplateRepository extends JpaRepository<Template, Long> {
    List<Template> findByDocumentType(String documentType);
    List<Template> findByLaneAndCarrierAndDocumentType(String lane, String carrier, String documentType);
    List<Template> findByLaneAndDocumentType(String lane, String documentType);
    List<Template> findByCarrierAndDocumentType(String carrier, String documentType);
    Template findByIsDefaultTrue();
}
