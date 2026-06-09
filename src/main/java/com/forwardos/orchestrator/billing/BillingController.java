package com.forwardos.orchestrator.billing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/webhook")
public class BillingController {
    private static final Logger log = LoggerFactory.getLogger(BillingController.class);

    @PostMapping("/stripe")
    public ResponseEntity<String> stripeWebhook(@RequestBody String payload, @RequestHeader(value = "Stripe-Signature", required = false) String sig) {
        // Placeholder: in production verify signature using Stripe SDK and endpoint secret
        log.info("Received Stripe webhook; sig={}", sig);
        log.debug("Payload: {}", payload);
        // Minimal processing: respond 200 to acknowledge
        return ResponseEntity.ok("received");
    }
}
