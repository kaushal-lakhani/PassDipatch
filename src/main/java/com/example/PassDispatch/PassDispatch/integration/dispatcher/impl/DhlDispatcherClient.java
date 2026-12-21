package com.example.PassDispatch.PassDispatch.integration.dispatcher.impl;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.DispatcherClient;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.CancelDispatchResponse;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.DispatchResponse;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.TrackingStatusResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.Map;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class DhlDispatcherClient implements DispatcherClient {

    private final RestClient restClient = RestClient.builder()
            .requestFactory(new JdkClientHttpRequestFactory(
                    HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
            ))
            .build();

    @Override
    public boolean supports(Dispatcher dispatcher) {
        return dispatcher != null
                && dispatcher.getName() != null
                && dispatcher.getName().toLowerCase().contains("dhl");
    }

    @Override
    @SuppressWarnings("unchecked")
    public DispatchResponse dispatch(DispatchOrder order, Dispatcher dispatcher) {
        String baseUrl = normalizeBaseUrl(dispatcher.getApiBaseURL());
        Map<String, Object> payload = Map.of(
                "orderId", order.getBankOrderRef(),
                "productCode", order.getServiceType().name(),
                "receiverName", order.getRecipientName(),
                "receiverPhone", order.getRecipientPhone(),
                "destination", Map.of(
                        "street", order.getDeliveryAddress(),
                        "postalCode", order.getPincode(),
                        "region", order.getDestinationState().name()
                ),
                "contents", order.getProduct().getProductType().name()
        );

        try {
            Map<String, Object> res = restClient.post()
                    .uri(baseUrl + "/shipments")
                    .header("Authorization", "Bearer " + (dispatcher.getApiKey() != null ? dispatcher.getApiKey() : ""))
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            String trackingId = res != null ? (String) res.get("shipmentTrackingId") : null;
            String statusCode = res != null ? (String) res.get("statusCode") : null;
            String detail = res != null ? (String) res.get("detail") : "Dispatched via DHL";

            log.atInfo().setMessage("[DHL] Shipment {} manifested at {}")
                    .addArgument(trackingId).addArgument(baseUrl).log();
            return new DispatchResponse(trackingId != null, trackingId, mapStatus(statusCode), detail);
        } catch (Exception ex) {
            log.atError().setMessage("[DHL] Dispatch failed at {}: {}")
                    .addArgument(baseUrl).addArgument(ex.getMessage()).log();
            return new DispatchResponse(false, null, OrderStatus.FAILED, ex.getMessage());
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public TrackingStatusResponse track(String trackingId, Dispatcher dispatcher) {
        String baseUrl = normalizeBaseUrl(dispatcher.getApiBaseURL());
        Map<String, Object> res = restClient.get()
                .uri(baseUrl + "/shipments/{trackingId}/tracking", trackingId)
                .header("Authorization", "Bearer " + (dispatcher.getApiKey() != null ? dispatcher.getApiKey() : ""))
                .retrieve()
                .body(Map.class);

        String statusCode = res != null ? (String) res.get("statusCode") : null;
        String detail = res != null ? (String) res.get("detail") : "Tracked via DHL";
        return new TrackingStatusResponse(trackingId, mapStatus(statusCode), detail);
    }

    @Override
    @SuppressWarnings("unchecked")
    public CancelDispatchResponse cancel(String trackingId, Dispatcher dispatcher) {
        String baseUrl = normalizeBaseUrl(dispatcher.getApiBaseURL());
        Map<String, Object> res = restClient.delete()
                .uri(baseUrl + "/shipments/{trackingId}", trackingId)
                .header("Authorization", "Bearer " + (dispatcher.getApiKey() != null ? dispatcher.getApiKey() : ""))
                .retrieve()
                .body(Map.class);

        String status = res != null ? (String) res.get("status") : null;
        String detail = res != null ? (String) res.get("detail") : "Cancelled at DHL";
        return new CancelDispatchResponse("CANCELLED".equalsIgnoreCase(status), detail);
    }

    private OrderStatus mapStatus(String statusCode) {
        if (statusCode == null) return OrderStatus.DISPATCHED;
        return switch (statusCode.toUpperCase()) {
            case "TRANSIT" -> OrderStatus.IN_TRANSIT;
            case "DELIVERED" -> OrderStatus.DELIVERED;
            case "CANCELLED" -> OrderStatus.CANCELLED;
            case "FAILED" -> OrderStatus.FAILED;
            default -> OrderStatus.DISPATCHED;
        };
    }

    private String normalizeBaseUrl(String rawUrl) {
        String trimmed = rawUrl != null ? rawUrl.trim().replaceAll("/+$", "") : "";
        return (trimmed.startsWith("http://") || trimmed.startsWith("https://"))
                ? trimmed
                : "http://" + trimmed;
    }
}
