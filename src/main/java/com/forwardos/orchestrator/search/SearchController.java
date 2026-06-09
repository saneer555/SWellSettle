package com.forwardos.orchestrator.search;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/api/{tenantId}/search")
public class SearchController {
    private final SearchService searchService;

    public SearchController(SearchService searchService) { this.searchService = searchService; }

    @GetMapping
    public String ui(@PathVariable String tenantId, @RequestParam(required = false) String term, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size, Model model) {
        var list = searchService.search(UUID.fromString(tenantId), term, page, size);
        model.addAttribute("items", list);
        model.addAttribute("term", term);
        model.addAttribute("tenantId", tenantId);
        return "search";
    }

    @GetMapping("/json")
    public ResponseEntity<List<DocumentProcessingState>> api(@PathVariable String tenantId, @RequestParam String term, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        var list = searchService.search(UUID.fromString(tenantId), term, page, size);
        return ResponseEntity.ok(list);
    }
}
