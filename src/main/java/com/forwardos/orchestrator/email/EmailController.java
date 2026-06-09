package com.forwardos.orchestrator.email;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/email")
public class EmailController {
    private final EmailInboxService inboxService;
    private final EmailIngestionService ingestionService;

    public EmailController(EmailInboxService inboxService, EmailIngestionService ingestionService) {
        this.inboxService = inboxService;
        this.ingestionService = ingestionService;
    }

    @GetMapping("/inboxes/{tenantId}")
    public ResponseEntity<List<EmailInbox>> list(@PathVariable String tenantId) {
        List<EmailInbox> list = inboxService.listByTenant(UUID.fromString(tenantId));
        return ResponseEntity.ok(list);
    }

    @PostMapping("/inboxes/{tenantId}")
    public ResponseEntity<EmailInbox> create(@PathVariable String tenantId, @RequestBody EmailInbox dto) {
        EmailInbox created = inboxService.createInbox(UUID.fromString(tenantId), dto.getName(), dto.getHost(), dto.getPort(), dto.getUsername(), dto.getFolder(), dto.getUseSsl());
        return ResponseEntity.ok(created);
    }

    @PostMapping("/poll/{inboxId}")
    public ResponseEntity<String> pollNow(@PathVariable Long inboxId) throws Exception {
        EmailInbox inbox = inboxService.listByTenant(null).stream().filter(i->i.getId().equals(inboxId)).findFirst().orElse(null);
        if (inbox==null) return ResponseEntity.notFound().build();
        ingestionService.pollInbox(inbox);
        return ResponseEntity.ok("polled");
    }
}
