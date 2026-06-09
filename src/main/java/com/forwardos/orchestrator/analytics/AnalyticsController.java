package com.forwardos.orchestrator.analytics;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) { this.analyticsService = analyticsService; }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("tenantId", "00000000-0000-0000-0000-000000000001");
        return "analytics";
    }

    @GetMapping("/data/{tenantId}/{days}")
    @ResponseBody
    public ResponseEntity<List<AnalyticsRecord>> data(@PathVariable String tenantId, @PathVariable int days) {
        var list = analyticsService.getLastDays(UUID.fromString(tenantId), days);
        return ResponseEntity.ok(list);
    }
}
