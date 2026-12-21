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
public class BlueDartDispatcherClient implements DispatcherClient {

    private final RestClient restClient = RestClient.builder()
            .requestFactory(new JdkClientHttpRequestFactory(
                    HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
            ))
            .build();

    @Override
    public boolean supports(Dispatcher dispatcher) {
        return dispatcher != null
                && dispatcher.getName() != null
                && dispatcher.getName().toLowerCase().contains("bluedart");
    }

    @Override
    @SuppressWarnings("unchecked")
    public DispatchResponse dispatch(DispatchOrder order, Dispatcher dispatcher) {
        String baseUrl = normalizeBaseUrl(dispatcher.getApiBaseURL());
        Map<String, Object> payload = Map.of(
                "referenceNo", order.getBankOrderRef(),
                "serviceMode", order.getServiceType().name(),
                "consignee", Map.of(
                        "name", order.getRecipientName(),
                        "mobile", order.getRecipientPhone(),
                        "addressLine", order.getDeliveryAddress(),
                        "pinCode", order.getPincode(),
                        "state", order.getDestinationState().name()
                ),
                "parcelType", order.getProduct().getProductType().name()
        );

        try {
            Map<String, Object> res = restClient.post()
                    .uri(baseUrl + "/api/v1/waybills")
                    .header("X-BlueDart-Key", dispatcher.getApiKey() != null ? dispatcher.getApiKey() : "")
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            String awb = res != null ? (String) res.get("awbNumber") : null;
            String state = res != null ? (String) res.get("shipmentState") : null;
            String remarks = res != null ? (String) res.get("remarks") : "Dispatched via BlueDart";

            log.atInfo().setMessage("[BlueDart] Waybill {} booked at {}")
                    .addArgument(awb).addArgument(baseUrl).log();
            return new DispatchResponse(awb != null, awb, mapStatus(state), remarks);
        } catch (Exception ex) {
            log.atError().setMessage("[BlueDart] Dispatch failed at {}: {}")
                    .addArgument(baseUrl).addArgument(ex.getMessage()).log();
            return new DispatchResponse(false, null, OrderStatus.FAILED, ex.getMessage());
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public TrackingStatusResponse track(String trackingId, Dispatcher dispatcher) {
        String baseUrl = normalizeBaseUrl(dispatcher.getApiBaseURL());
        Map<String, Object> res = restClient.get()
                .uri(baseUrl + "/api/v1/waybills/{awb}", trackingId)
                .header("X-BlueDart-Key", dispatcher.getApiKey() != null ? dispatcher.getApiKey() : "")
                .retrieve()
                .body(Map.class);

        String state = res != null ? (String) res.get("shipmentState") : null;
        String remarks = res != null ? (String) res.get("remarks") : "Tracked via BlueDart";
        return new TrackingStatusResponse(trackingId, mapStatus(state), remarks);
    }

    @Override
    @SuppressWarnings("unchecked")
    public CancelDispatchResponse cancel(String trackingId, Dispatcher dispatcher) {
        String baseUrl = normalizeBaseUrl(dispatcher.getApiBaseURL());
        Map<String, Object> res = restClient.post()
                .uri(baseUrl + "/api/v1/waybills/{awb}/cancel", trackingId)
                .header("X-BlueDart-Key", dispatcher.getApiKey() != null ? dispatcher.getApiKey() : "")
                .retrieve()
                .body(Map.class);

        boolean cancelled = res != null && Boolean.TRUE.equals(res.get("cancelled"));
        String remarks = res != null ? (String) res.get("remarks") : "Cancelled at BlueDart";
        return new CancelDispatchResponse(cancelled, remarks);
    }

    private OrderStatus mapStatus(String state) {
        if (state == null) return OrderStatus.DISPATCHED;
        return switch (state.toUpperCase()) {
            case "IN_TRANSIT" -> OrderStatus.IN_TRANSIT;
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
