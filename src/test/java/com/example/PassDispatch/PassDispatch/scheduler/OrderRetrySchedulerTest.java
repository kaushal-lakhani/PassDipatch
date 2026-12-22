package com.example.PassDispatch.PassDispatch.scheduler;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.service.DispatchOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderRetrySchedulerTest {

    @Mock
    private DispatchOrderRepository dispatchOrderRepository;

    @Mock
    private DispatchOrderService dispatchOrderService;

    private OrderRetryScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new OrderRetryScheduler(
                dispatchOrderRepository,
                dispatchOrderService,
                30_000L,
                2.0,
                100_000L,
                3
        );
    }

    @Test
    void calculatesExponentialBackoffWithCap() {
        assertEquals(30_000L, scheduler.calculateBackoffDelayMs(0));
        assertEquals(60_000L, scheduler.calculateBackoffDelayMs(1));
        assertEquals(100_000L, scheduler.calculateBackoffDelayMs(2)); // 120_000 capped at 100_000
        assertEquals(100_000L, scheduler.calculateBackoffDelayMs(5));
    }

    @Test
    void retriesOnlyOrdersPastBackoffWindowAndIsolatesFailures() {
        LocalDateTime now = LocalDateTime.now();

        DispatchOrder dueOrder = new DispatchOrder();
        dueOrder.setOrderId(1L);
        dueOrder.setStatus(OrderStatus.RECEIVED);
        dueOrder.setRetryCount(0);
        dueOrder.setUpdatedAt(now.minusSeconds(35)); // > 30s backoff

        DispatchOrder notDueOrder = new DispatchOrder();
        notDueOrder.setOrderId(2L);
        notDueOrder.setStatus(OrderStatus.RECEIVED);
        notDueOrder.setRetryCount(1);
        notDueOrder.setUpdatedAt(now.minusSeconds(40)); // < 60s backoff

        DispatchOrder failingDueOrder = new DispatchOrder();
        failingDueOrder.setOrderId(3L);
        failingDueOrder.setStatus(OrderStatus.RECEIVED);
        failingDueOrder.setRetryCount(0);
        failingDueOrder.setUpdatedAt(now.minusSeconds(45));

        when(dispatchOrderRepository.findByStatusAndDispatcherIsNotNull(OrderStatus.RECEIVED))
                .thenReturn(List.of(failingDueOrder, notDueOrder, dueOrder));
        when(dispatchOrderService.retryDispatch(3L)).thenThrow(new RuntimeException("Transient failure"));

        scheduler.retryPendingOrders();

        verify(dispatchOrderService).retryDispatch(3L);
        verify(dispatchOrderService).retryDispatch(1L);
        verify(dispatchOrderService, never()).retryDispatch(2L);
    }
}
