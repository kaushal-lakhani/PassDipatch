package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.service.WebhookService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/webhooks")
@Slf4j
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/dhl")
    public ResponseEntity<ResourceUpdateDTO> handleDhlWebhook(
            @RequestHeader(value = "X-DHL-Signature", required = false) String signature,
            @RequestBody byte[] rawBody
    ) {
        OrderStatus status = webhookService.handleDhlWebhook(rawBody, signature);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(
                        HttpStatus.OK.value(),
                        "DHL webhook processed",
                        Map.of("status", status)
                ));
    }

    @PostMapping("/bluedart")
    public ResponseEntity<ResourceUpdateDTO> handleBlueDartWebhook(
            @RequestHeader(value = "X-BlueDart-Signature", required = false) String signature,
            @RequestBody byte[] rawBody
    ) {
        OrderStatus status = webhookService.handleBlueDartWebhook(rawBody, signature);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(
                        HttpStatus.OK.value(),
                        "BlueDart webhook processed",
                        Map.of("status", status)
                ));
    }
}
