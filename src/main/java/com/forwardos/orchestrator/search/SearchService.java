package com.forwardos.orchestrator.search;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import com.forwardos.orchestrator.repository.DocumentProcessingStateRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SearchService {
    private final DocumentProcessingStateRepository repo;

    public SearchService(DocumentProcessingStateRepository repo) {
        this.repo = repo;
    }

    public List<DocumentProcessingState> search(UUID tenantId, String term, int page, int size) {
        if (term == null || term.isBlank()) return repo.findByTenantId(tenantId);
        List<DocumentProcessingState> all = repo.searchByTenantAndTerm(tenantId, term);
        if (page < 0) page = 0; if (size <= 0) size = 50;
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return all.subList(from, to);
    }
}
