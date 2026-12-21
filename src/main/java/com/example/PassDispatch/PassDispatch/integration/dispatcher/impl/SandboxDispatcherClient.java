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
@Order(Ordered.LOWEST_PRECEDENCE)
@Slf4j
public class SandboxDispatcherClient implements DispatcherClient {

    @Override
    public boolean supports(Dispatcher dispatcher) {
        return dispatcher != null;
    }

    @Override
    public DispatchResponse dispatch(DispatchOrder order, Dispatcher dispatcher) {
        String trackingId = "TRK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.atInfo().setMessage("[Sandbox] Dispatched order {} via {} ({}) -> trackingId={}")
                .addArgument(order.getBankOrderRef())
                .addArgument(dispatcher.getName())
                .addArgument(dispatcher.getApiBaseURL())
                .addArgument(trackingId)
                .log();
        return new DispatchResponse(true, trackingId, OrderStatus.DISPATCHED, "Dispatched via sandbox client");
    }

    @Override
    public TrackingStatusResponse track(String trackingId, Dispatcher dispatcher) {
        log.atInfo().setMessage("[Sandbox] Tracking {} via {}")
                .addArgument(trackingId)
                .addArgument(dispatcher.getName())
                .log();
        return new TrackingStatusResponse(trackingId, OrderStatus.IN_TRANSIT, "Package in transit (sandbox)");
    }

    @Override
    public CancelDispatchResponse cancel(String trackingId, Dispatcher dispatcher) {
        log.atInfo().setMessage("[Sandbox] Cancelled {} via {}")
                .addArgument(trackingId)
                .addArgument(dispatcher.getName())
                .log();
        return new CancelDispatchResponse(true, "Cancelled via sandbox client");
    }
}
