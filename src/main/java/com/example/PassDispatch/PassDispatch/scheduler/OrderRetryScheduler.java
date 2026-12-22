package com.example.PassDispatch.PassDispatch.scheduler;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.service.DispatchOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Periodically retries dispatch for orders stuck in {@link OrderStatus#RECEIVED}
 * using exponential backoff between attempts.
 */
@Component
@Slf4j
public class OrderRetryScheduler {

    private final DispatchOrderRepository dispatchOrderRepository;
    private final DispatchOrderService dispatchOrderService;
    private final long baseDelayMs;
    private final double multiplier;
    private final long maxDelayMs;
    private final int maxAttempts;

    public OrderRetryScheduler(
            DispatchOrderRepository dispatchOrderRepository,
            DispatchOrderService dispatchOrderService,
            @Value("${app.dispatch.retry.base-delay-ms:30000}") long baseDelayMs,
            @Value("${app.dispatch.retry.multiplier:2.0}") double multiplier,
            @Value("${app.dispatch.retry.max-delay-ms:300000}") long maxDelayMs,
            @Value("${app.dispatch.retry.max-attempts:3}") int maxAttempts
    ) {
        this.dispatchOrderRepository = dispatchOrderRepository;
        this.dispatchOrderService = dispatchOrderService;
        this.baseDelayMs = baseDelayMs;
        this.multiplier = multiplier;
        this.maxDelayMs = maxDelayMs;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${app.dispatch.retry.poll-interval-ms:10000}")
    public void retryPendingOrders() {
        List<DispatchOrder> pendingOrders =
                dispatchOrderRepository.findByStatusAndDispatcherIsNotNull(OrderStatus.RECEIVED);

        if (pendingOrders.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        int retried = 0;

        for (DispatchOrder order : pendingOrders) {
            if (!isDueForRetry(order, now)) {
                continue;
            }
            retried++;
            try {
                dispatchOrderService.retryDispatch(order.getOrderId());
            } catch (Exception ex) {
                log.atError()
                        .setMessage("Unexpected error retrying dispatch for order {}: {}")
                        .addArgument(order.getOrderId())
                        .addArgument(ex.getMessage())
                        .log();
            }
        }

        if (retried > 0) {
            log.atInfo()
                    .setMessage("Retry scheduler tick: processed {} of {} pending RECEIVED order(s)")
                    .addArgument(retried)
                    .addArgument(pendingOrders.size())
                    .log();
        }
    }

    boolean isDueForRetry(DispatchOrder order, LocalDateTime now) {
        if (order.getRetryCount() >= maxAttempts) {
            return true;
        }
        LocalDateTime lastAttemptAt = order.getUpdatedAt() != null ? order.getUpdatedAt() : order.getCreatedAt();
        if (lastAttemptAt == null) {
            return true;
        }
        long elapsedMs = Duration.between(lastAttemptAt, now).toMillis();
        return elapsedMs >= calculateBackoffDelayMs(order.getRetryCount());
    }

    long calculateBackoffDelayMs(int retryCount) {
        double rawDelay = baseDelayMs * Math.pow(multiplier, Math.max(0, retryCount));
        if (Double.isInfinite(rawDelay) || rawDelay >= maxDelayMs) {
            return maxDelayMs;
        }
        return Math.round(rawDelay);
    }
}
