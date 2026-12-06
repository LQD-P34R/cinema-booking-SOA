package com.cinema.payment.controller;

import com.cinema.payment.service.PayOSWebhookService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.payos.model.webhooks.Webhook;

import java.util.Map;

@RestController
@ConditionalOnProperty(name = "payment.provider", havingValue = "payos")
public class PayOSWebhookController {

    private final PayOSWebhookService webhookService;

    public PayOSWebhookController(PayOSWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/webhooks/payos")
    public ResponseEntity<Map<String, Boolean>> receive(@RequestBody Webhook webhook) {
        webhookService.handle(webhook);
        return ResponseEntity.ok(Map.of("received", true));
    }
}
