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
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class BlueDartDispatcherClient implements DispatcherClient {

    @Override
    public boolean supports(Dispatcher dispatcher) {
        return dispatcher != null
                && dispatcher.getName() != null
                && dispatcher.getName().toLowerCase().contains("bluedart");
    }

    @Override
    public DispatchResponse dispatch(DispatchOrder order, Dispatcher dispatcher) {
        String trackingId = "BD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.atInfo().setMessage("[BlueDart] Dispatched order {} to {} ({}) -> trackingId={}")
                .addArgument(order.getBankOrderRef())
                .addArgument(dispatcher.getName())
                .addArgument(dispatcher.getApiBaseURL())
                .addArgument(trackingId)
                .log();
        return new DispatchResponse(true, trackingId, OrderStatus.DISPATCHED, "Dispatched via BlueDart Express");
    }

    @Override
    public TrackingStatusResponse track(String trackingId, Dispatcher dispatcher) {
        log.atInfo().setMessage("[BlueDart] Tracking {} at {}")
                .addArgument(trackingId)
                .addArgument(dispatcher.getApiBaseURL())
                .log();
        return new TrackingStatusResponse(trackingId, OrderStatus.IN_TRANSIT, "Package in transit at BlueDart hub");
    }

    @Override
    public CancelDispatchResponse cancel(String trackingId, Dispatcher dispatcher) {
        log.atInfo().setMessage("[BlueDart] Cancelling {} at {}")
                .addArgument(trackingId)
                .addArgument(dispatcher.getApiBaseURL())
                .log();
        return new CancelDispatchResponse(true, "Cancelled via BlueDart Express");
    }
}
