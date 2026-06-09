package com.forwardos.orchestrator.search;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class MeiliPlaceholder {
    // Placeholder for future Meilisearch integration
    public void indexDocument(String indexName, String id, Map<String,Object> doc) {
        // no-op for now
    }

    public List<Map<String,Object>> search(String indexName, String q, int offset, int limit) {
        throw new UnsupportedOperationException("Meilisearch integration not yet implemented");
    }
}
