package com.example.PassDispatch.PassDispatch.service.scoring;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SuccessRateScoringFactor implements DispatcherScoringFactor {

    private static final double NEUTRAL_COLD_START_SCORE = 75.0;
    private static final List<OrderStatus> SUCCESS_STATUSES = List.of(
            OrderStatus.DISPATCHED,
            OrderStatus.IN_TRANSIT,
            OrderStatus.DELIVERED);
    private static final List<OrderStatus> FAILURE_STATUSES = List.of(OrderStatus.FAILED);

    private final DispatchOrderRepository dispatchOrderRepository;

    public SuccessRateScoringFactor(DispatchOrderRepository dispatchOrderRepository) {
        this.dispatchOrderRepository = dispatchOrderRepository;
    }

    @Override
    public String name() {
        return "SUCCESS_RATE";
    }

    @Override
    public double weight() {
        return 0.30;
    }

    @Override
    public double score(Dispatcher candidate, List<Dispatcher> allCandidates,
            Map<Long, Double> avgDeliveryDaysByDispatcher) {
        long successCount = dispatchOrderRepository
                .countByDispatcherDispatcherIdAndStatusIn(candidate.getDispatcherId(), SUCCESS_STATUSES);
        long failCount = dispatchOrderRepository
                .countByDispatcherDispatcherIdAndStatusIn(candidate.getDispatcherId(), FAILURE_STATUSES);

        long total = successCount + failCount;
        if (total == 0) {
            return NEUTRAL_COLD_START_SCORE;
        }
        return 100.0 * successCount / total;
    }
}
