package com.forwardos.orchestrator.review;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/api/{tenantId}/reviews")
public class ReviewController {
    private final ReviewService service;

    public ReviewController(ReviewService service) { this.service = service; }

    @GetMapping
    public String reviewQueue(@PathVariable String tenantId, Model model) {
        List<DocumentProcessingState> list = service.listReviewQueue(UUID.fromString(tenantId));
        model.addAttribute("items", list);
        model.addAttribute("tenantId", tenantId);
        return "review_queue";
    }

    @PostMapping("/{documentId}/approve")
    public ResponseEntity<String> approve(@PathVariable String tenantId, @PathVariable String documentId) {
        service.approve(UUID.fromString(tenantId), UUID.fromString(documentId));
        return ResponseEntity.ok("approved");
    }

    @PostMapping("/{documentId}/reject")
    public ResponseEntity<String> reject(@PathVariable String tenantId, @PathVariable String documentId, @RequestParam(required = false) String reason) {
        service.reject(UUID.fromString(documentId), reason == null ? "rejected by reviewer" : reason);
        return ResponseEntity.ok("rejected");
    }
}
package com.forwardos.orchestrator.review;

import com.forwardos.orchestrator.model.DocumentProcessingState;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/api/{tenantId}/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) { this.reviewService = reviewService; }

    @GetMapping
    public ResponseEntity<List<DocumentProcessingState>> list(@PathVariable String tenantId) {
        return ResponseEntity.ok(reviewService.listReviewQueue(UUID.fromString(tenantId)));
    }

    @PostMapping("/{documentId}/approve")
    public ResponseEntity<?> approve(@PathVariable String tenantId, @PathVariable String documentId) {
        reviewService.approve(UUID.fromString(tenantId), UUID.fromString(documentId));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{documentId}/reject")
    public ResponseEntity<?> reject(@PathVariable String tenantId, @PathVariable String documentId, @RequestParam(required = false) String reason) {
        reviewService.reject(UUID.fromString(tenantId), UUID.fromString(documentId), reason == null ? "rejected" : reason);
        return ResponseEntity.ok().build();
    }
}
