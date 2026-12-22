package com.example.PassDispatch.PassDispatch.service.scoring;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ActiveLoadScoringFactor implements DispatcherScoringFactor {

    private static final List<OrderStatus> ACTIVE_STATUSES = List.of(
            OrderStatus.ASSIGNED,
            OrderStatus.DISPATCHED,
            OrderStatus.IN_TRANSIT);

    private final DispatchOrderRepository dispatchOrderRepository;

    public ActiveLoadScoringFactor(DispatchOrderRepository dispatchOrderRepository) {
        this.dispatchOrderRepository = dispatchOrderRepository;
    }

    @Override
    public String name() {
        return "ACTIVE_LOAD";
    }

    @Override
    public double weight() {
        return 0.20;
    }

    @Override
    public double score(Dispatcher candidate, List<Dispatcher> allCandidates,
            Map<Long, Double> avgDeliveryDaysByDispatcher) {
        long minLoad = Long.MAX_VALUE;
        long maxLoad = Long.MIN_VALUE;
        Map<Long, Long> loads = new HashMap<>();

        for (Dispatcher d : allCandidates) {
            long load = dispatchOrderRepository.countByDispatcherDispatcherIdAndStatusIn(d.getDispatcherId(),
                    ACTIVE_STATUSES);
            loads.put(d.getDispatcherId(), load);
            if (load < minLoad)
                minLoad = load;
            if (load > maxLoad)
                maxLoad = load;
        }

        if (maxLoad == minLoad) {
            return 100.0;
        }

        long candidateLoad = loads.getOrDefault(candidate.getDispatcherId(), 0L);
        return 100.0 * (maxLoad - candidateLoad) / (maxLoad - minLoad);
    }
}
