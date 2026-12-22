package com.example.PassDispatch.PassDispatch.service.scoring;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DeliverySpeedScoringFactor implements DispatcherScoringFactor {

    private static final double NEUTRAL_COLD_START_SCORE = 50.0;

    @Override
    public String name() {
        return "DELIVERY_SPEED";
    }

    @Override
    public double weight() {
        return 0.25;
    }

    @Override
    public double score(Dispatcher candidate, List<Dispatcher> allCandidates,
            Map<Long, Double> avgDeliveryDaysByDispatcher) {
        double minDays = Double.MAX_VALUE;
        double maxDays = Double.MIN_VALUE;
        boolean anyHistory = false;

        for (Dispatcher d : allCandidates) {
            Double days = avgDeliveryDaysByDispatcher.get(d.getDispatcherId());
            if (days != null) {
                anyHistory = true;
                if (days < minDays)
                    minDays = days;
                if (days > maxDays)
                    maxDays = days;
            }
        }

        if (!anyHistory) {
            return 100.0;
        }

        Double candidateDays = avgDeliveryDaysByDispatcher.get(candidate.getDispatcherId());
        if (candidateDays == null) {
            return NEUTRAL_COLD_START_SCORE;
        }

        if (Double.compare(maxDays, minDays) == 0) {
            return 100.0;
        }

        return 100.0 * (maxDays - candidateDays) / (maxDays - minDays);
    }
}
