package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.webhook.BlueDartWebhookDTO;
import com.example.PassDispatch.PassDispatch.dto.webhook.DhlWebhookDTO;
import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.exception.IdNotFoundException;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.service.WebhookService;
import com.example.PassDispatch.PassDispatch.util.WebhookSignatureVerifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
public class WebhookServiceImpl implements WebhookService {

    private static final Set<OrderStatus> TERMINAL_STATUSES = Set.of(
            OrderStatus.DELIVERED,
            OrderStatus.CANCELLED,
            OrderStatus.FAILED
    );

    private static final Map<String, OrderStatus> STATUS_MAPPING = Map.of(
            "MANIFESTED", OrderStatus.DISPATCHED,
            "BOOKED", OrderStatus.DISPATCHED,
            "DISPATCHED", OrderStatus.DISPATCHED,
            "TRANSIT", OrderStatus.IN_TRANSIT,
            "IN_TRANSIT", OrderStatus.IN_TRANSIT,
            "DELIVERED", OrderStatus.DELIVERED,
            "CANCELLED", OrderStatus.CANCELLED,
            "FAILED", OrderStatus.FAILED
    );

    private final DispatchOrderRepository dispatchOrderRepository;
    private final WebhookSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper;
    private final String dhlSecret;
    private final String blueDartSecret;

    public WebhookServiceImpl(
            DispatchOrderRepository dispatchOrderRepository,
            WebhookSignatureVerifier signatureVerifier,
            ObjectMapper objectMapper,
            @Value("${app.webhook.dhl.secret:dhl-mock-webhook-secret}") String dhlSecret,
            @Value("${app.webhook.bluedart.secret:bluedart-mock-webhook-secret}") String blueDartSecret
    ) {
        this.dispatchOrderRepository = dispatchOrderRepository;
        this.signatureVerifier = signatureVerifier;
        this.objectMapper = objectMapper;
        this.dhlSecret = dhlSecret;
        this.blueDartSecret = blueDartSecret;
    }

    @Override
    @Transactional
    public OrderStatus handleDhlWebhook(byte[] rawPayload, String signature) {
        verifySignature(rawPayload, signature, dhlSecret, "DHL");
        DhlWebhookDTO payload = parsePayload(rawPayload, DhlWebhookDTO.class, "DHL");

        String trackingId = payload.getShipment() != null ? payload.getShipment().getShipmentTrackingId() : null;
        String statusCode = (payload.getShipment() != null && payload.getShipment().getStatus() != null)
                ? payload.getShipment().getStatus().getStatusCode()
                : null;

        return applyStatusUpdate("DHL", trackingId, statusCode);
    }

    @Override
    @Transactional
    public OrderStatus handleBlueDartWebhook(byte[] rawPayload, String signature) {
        verifySignature(rawPayload, signature, blueDartSecret, "BlueDart");
        BlueDartWebhookDTO payload = parsePayload(rawPayload, BlueDartWebhookDTO.class, "BlueDart");

        String trackingId = payload.getWaybill() != null ? payload.getWaybill().getAwbNo() : null;
        String state = payload.getWaybill() != null ? payload.getWaybill().getCurrentState() : null;

        return applyStatusUpdate("BlueDart", trackingId, state);
    }

    private void verifySignature(byte[] rawPayload, String signature, String secret, String provider) {
        if (!signatureVerifier.verify(rawPayload, signature, secret)) {
            throw new BaseException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid webhook signature",
                    provider + " webhook signature verification failed"
            );
        }
    }

    private <T> T parsePayload(byte[] rawPayload, Class<T> targetType, String provider) {
        try {
            return objectMapper.readValue(rawPayload, targetType);
        } catch (Exception ex) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Malformed " + provider + " webhook payload",
                    "Failed to parse " + provider + " webhook JSON: " + ex.getMessage()
            );
        }
    }

    private OrderStatus applyStatusUpdate(String provider, String trackingId, String rawStatus) {
        if (trackingId == null || trackingId.isBlank() || rawStatus == null || rawStatus.isBlank()) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Missing trackingId or status in " + provider + " webhook",
                    provider + " webhook missing trackingId=" + trackingId + ", status=" + rawStatus
            );
        }

        OrderStatus mappedStatus = STATUS_MAPPING.get(rawStatus.trim().toUpperCase(Locale.ROOT));
        if (mappedStatus == null) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported " + provider + " status: " + rawStatus,
                    "Unmapped " + provider + " status '" + rawStatus + "' for trackingId=" + trackingId
            );
        }

        DispatchOrder order = dispatchOrderRepository.findByTrackingId(trackingId.trim())
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Dispatch order not found for trackingId",
                        provider + " webhook received for unknown trackingId=" + trackingId
                ));

        if (TERMINAL_STATUSES.contains(order.getStatus()) || order.getStatus() == mappedStatus) {
            log.atInfo()
                    .setMessage("Ignored/idempotent {} webhook for order {} (trackingId={}): current={}, incoming={}")
                    .addArgument(provider)
                    .addArgument(order.getOrderId())
                    .addArgument(trackingId)
                    .addArgument(order.getStatus())
                    .addArgument(mappedStatus)
                    .log();
            return order.getStatus();
        }

        LocalDateTime now = LocalDateTime.now();
        order.setStatus(mappedStatus);
        order.setUpdatedAt(now);
        if (mappedStatus == OrderStatus.DELIVERED && order.getDeliveredOn() == null) {
            order.setDeliveredOn(now);
        }
        dispatchOrderRepository.save(order);

        log.atInfo()
                .setMessage("Updated order {} (trackingId={}) to {} via {} webhook")
                .addArgument(order.getOrderId())
                .addArgument(trackingId)
                .addArgument(mappedStatus)
                .addArgument(provider)
                .log();

        return mappedStatus;
    }
}
