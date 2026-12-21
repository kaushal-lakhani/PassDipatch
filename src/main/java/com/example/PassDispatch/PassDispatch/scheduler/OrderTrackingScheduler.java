package com.example.PassDispatch.PassDispatch.scheduler;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.service.DispatchOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class OrderTrackingScheduler {

    private static final List<OrderStatus> TRACKABLE_STATUSES = List.of(
            OrderStatus.DISPATCHED,
            OrderStatus.IN_TRANSIT
    );

    private final DispatchOrderRepository dispatchOrderRepository;
    private final DispatchOrderService dispatchOrderService;

    public OrderTrackingScheduler(
            DispatchOrderRepository dispatchOrderRepository,
            DispatchOrderService dispatchOrderService
    ) {
        this.dispatchOrderRepository = dispatchOrderRepository;
        this.dispatchOrderService = dispatchOrderService;
    }

    @Scheduled(fixedDelayString = "${app.tracking.sync-interval-ms:60000}")
    public void syncOrderTrackingStatuses() {
        List<DispatchOrder> pendingRetries = dispatchOrderRepository
                .findByStatusAndDispatcherIsNotNull(OrderStatus.RECEIVED);

        List<DispatchOrder> activeOrders = dispatchOrderRepository
                .findByStatusInAndTrackingIdIsNotNull(TRACKABLE_STATUSES);

        if (pendingRetries.isEmpty() && activeOrders.isEmpty()) {
            log.atInfo().setMessage("Tracking sync tick: 0 pending retries, 0 active orders to sync").log();
            return;
        }

        if (!pendingRetries.isEmpty()) {
            log.atInfo().setMessage("Retrying dispatch for {} RECEIVED orders")
                    .addArgument(pendingRetries.size())
                    .log();
            for (DispatchOrder order : pendingRetries) {
                try {
                    dispatchOrderService.retryDispatch(order.getOrderId());
                } catch (Exception ex) {
                    log.atWarn().setMessage("Retry dispatch error for order {}: {}")
                            .addArgument(order.getOrderId())
                            .addArgument(ex.getMessage())
                            .log();
                }
            }
        }

        if (!activeOrders.isEmpty()) {
            log.atInfo().setMessage("Tracking sync started for {} active orders")
                    .addArgument(activeOrders.size())
                    .log();
            for (DispatchOrder order : activeOrders) {
                try {
                    dispatchOrderService.trackOrder(order.getOrderId());
                } catch (Exception ex) {
                    log.atWarn().setMessage("Failed to sync tracking for order {} (trackingId={}): {}")
                            .addArgument(order.getOrderId())
                            .addArgument(order.getTrackingId())
                            .addArgument(ex.getMessage())
                            .log();
                }
            }
        }
    }
}
