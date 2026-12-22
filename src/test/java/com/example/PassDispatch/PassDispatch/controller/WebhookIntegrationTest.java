package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.util.WebhookSignatureVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WebhookIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebhookSignatureVerifier signatureVerifier;

    @MockitoBean
    private DispatchOrderRepository dispatchOrderRepository;

    @Test
    void dhlWebhookUpdatesOrderToDeliveredWithValidSignature() throws Exception {
        DispatchOrder order = new DispatchOrder();
        order.setOrderId(10L);
        order.setTrackingId("DHL-1234ABCD");
        order.setStatus(OrderStatus.DISPATCHED);

        when(dispatchOrderRepository.findByTrackingId("DHL-1234ABCD")).thenReturn(Optional.of(order));

        String payload = """
                {
                  "eventId": "evt_001",
                  "eventType": "shipment.tracking.updated",
                  "apiVersion": "2026-01",
                  "occurredAt": "2026-12-21T11:00:00Z",
                  "shipment": {
                    "shipmentTrackingId": "DHL-1234ABCD",
                    "orderReference": "ORD-1",
                    "serviceCode": "EXPRESS",
                    "status": {
                      "statusCode": "DELIVERED",
                      "description": "Delivered to recipient"
                    }
                  }
                }
                """;
        String sig = "sha256=" + signatureVerifier.computeHmacHex(
                payload.getBytes(StandardCharsets.UTF_8), "dhl-mock-webhook-secret");

        mockMvc.perform(post("/webhooks/dhl")
                        .header("X-DHL-Signature", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resource.status").value("DELIVERED"));

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertNotNull(order.getDeliveredOn());
        verify(dispatchOrderRepository).save(order);
    }

    @Test
    void blueDartWebhookUpdatesOrderToInTransitWithValidSignature() throws Exception {
        DispatchOrder order = new DispatchOrder();
        order.setOrderId(20L);
        order.setTrackingId("BD-9988AABB");
        order.setStatus(OrderStatus.DISPATCHED);

        when(dispatchOrderRepository.findByTrackingId("BD-9988AABB")).thenReturn(Optional.of(order));

        String payload = """
                {
                  "webhook_type": "WAYBILL_STATUS_CHANGE",
                  "transmission_id": "BD-TX-123",
                  "generated_epoch": 1797850800,
                  "waybill": {
                    "awb_no": "BD-9988AABB",
                    "client_ref_no": "ORD-2",
                    "current_state": "IN_TRANSIT",
                    "remarks": "Departed hub"
                  }
                }
                """;
        String sig = signatureVerifier.computeHmacHex(
                payload.getBytes(StandardCharsets.UTF_8), "bluedart-mock-webhook-secret");

        mockMvc.perform(post("/webhooks/bluedart")
                        .header("X-BlueDart-Signature", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resource.status").value("IN_TRANSIT"));

        assertEquals(OrderStatus.IN_TRANSIT, order.getStatus());
        assertNull(order.getDeliveredOn());
        verify(dispatchOrderRepository).save(order);
    }

    @Test
    void invalidSignatureReturns401() throws Exception {
        mockMvc.perform(post("/webhooks/dhl")
                        .header("X-DHL-Signature", "sha256=deadbeef")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shipment\":{\"shipmentTrackingId\":\"DHL-1\",\"status\":{\"statusCode\":\"TRANSIT\"}}}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid webhook signature"));

        mockMvc.perform(post("/webhooks/bluedart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"waybill\":{\"awb_no\":\"BD-1\",\"current_state\":\"IN_TRANSIT\"}}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid webhook signature"));
    }

    @Test
    void terminalOrderIgnoresDuplicateOrRegressingWebhookIdempotently() throws Exception {
        DispatchOrder order = new DispatchOrder();
        order.setOrderId(30L);
        order.setTrackingId("DHL-DONE");
        order.setStatus(OrderStatus.DELIVERED);

        when(dispatchOrderRepository.findByTrackingId("DHL-DONE")).thenReturn(Optional.of(order));

        String payload = """
                {
                  "shipment": {
                    "shipmentTrackingId": "DHL-DONE",
                    "status": { "statusCode": "TRANSIT" }
                  }
                }
                """;
        String sig = "sha256=" + signatureVerifier.computeHmacHex(
                payload.getBytes(StandardCharsets.UTF_8), "dhl-mock-webhook-secret");

        mockMvc.perform(post("/webhooks/dhl")
                        .header("X-DHL-Signature", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resource.status").value("DELIVERED"));

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        verify(dispatchOrderRepository, never()).save(any());
    }
}
