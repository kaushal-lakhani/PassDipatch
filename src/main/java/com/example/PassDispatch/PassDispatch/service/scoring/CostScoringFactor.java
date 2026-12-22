package com.example.PassDispatch.PassDispatch.service.scoring;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class CostScoringFactor implements DispatcherScoringFactor {

    @Override
    public String name() {
        return "COST";
    }

    @Override
    public double weight() {
        return 0.25;
    }

    @Override
    public double score(Dispatcher candidate, List<Dispatcher> allCandidates,
            Map<Long, Double> avgDeliveryDaysByDispatcher) {
        double minCost = Double.MAX_VALUE;
        double maxCost = Double.MIN_VALUE;

        for (Dispatcher d : allCandidates) {
            double c = toCost(d.getAvgOrderCost());
            if (c < minCost)
                minCost = c;
            if (c > maxCost)
                maxCost = c;
        }

        if (Double.compare(maxCost, minCost) == 0) {
            return 100.0;
        }

        double candidateCost = toCost(candidate.getAvgOrderCost());
        return 100.0 * (maxCost - candidateCost) / (maxCost - minCost);
    }

    private double toCost(BigDecimal cost) {
        return cost != null ? cost.doubleValue() : 0.0;
    }
}
