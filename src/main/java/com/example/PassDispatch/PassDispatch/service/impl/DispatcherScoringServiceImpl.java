package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.service.DispatcherScoringService;
import com.example.PassDispatch.PassDispatch.service.scoring.DispatcherScoringFactor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Slf4j
public class DispatcherScoringServiceImpl implements DispatcherScoringService {

    private static final double SCORE_TIE_EPSILON = 1e-6;

    private final List<DispatcherScoringFactor> scoringFactors;
    private final DispatchOrderRepository dispatchOrderRepository;

    public DispatcherScoringServiceImpl(
            List<DispatcherScoringFactor> scoringFactors,
            DispatchOrderRepository dispatchOrderRepository
    ) {
        this.scoringFactors = scoringFactors;
        this.dispatchOrderRepository = dispatchOrderRepository;
    }

    @Override
    public Dispatcher selectBestDispatcher(List<Dispatcher> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            throw new BaseException(
                    HttpStatus.NOT_FOUND,
                    "No eligible dispatcher candidates available",
                    "selectBestDispatcher called with empty candidate list"
            );
        }

        if (candidates.size() == 1) {
            return candidates.get(0);
        }

        Map<Long, Double> avgDeliveryDaysByDispatcher = new HashMap<>();
        for (Dispatcher candidate : candidates) {
            Double avgDays = dispatchOrderRepository.getAverageDeliveryDaysByDispatcher(candidate.getDispatcherId());
            avgDeliveryDaysByDispatcher.put(candidate.getDispatcherId(), avgDays);
        }

        double totalWeight = scoringFactors.stream().mapToDouble(DispatcherScoringFactor::weight).sum();
        double maxScore = -1.0;
        List<Dispatcher> topTied = new ArrayList<>();

        for (Dispatcher candidate : candidates) {
            double weightedSum = 0.0;
            for (DispatcherScoringFactor factor : scoringFactors) {
                double factorScore = factor.score(candidate, candidates, avgDeliveryDaysByDispatcher);
                weightedSum += factor.weight() * factorScore;
            }
            double finalScore = totalWeight > 0 ? (weightedSum / totalWeight) : 0.0;

            log.atInfo().setMessage("Scored dispatcher {} ({}) -> score={}, avgCost={}, avgDeliveryDays={}")
                    .addArgument(candidate.getDispatcherId())
                    .addArgument(candidate.getName())
                    .addArgument(String.format("%.2f", finalScore))
                    .addArgument(candidate.getAvgOrderCost())
                    .addArgument(avgDeliveryDaysByDispatcher.get(candidate.getDispatcherId()))
                    .log();

            if (finalScore > maxScore + SCORE_TIE_EPSILON) {
                maxScore = finalScore;
                topTied.clear();
                topTied.add(candidate);
            } else if (Math.abs(finalScore - maxScore) <= SCORE_TIE_EPSILON) {
                topTied.add(candidate);
            }
        }

        Dispatcher selected = topTied.size() == 1
                ? topTied.get(0)
                : topTied.get(ThreadLocalRandom.current().nextInt(topTied.size()));

        log.atInfo().setMessage("Selected dispatcher {} ({}) with top score {} (tied count: {})")
                .addArgument(selected.getDispatcherId())
                .addArgument(selected.getName())
                .addArgument(String.format("%.2f", maxScore))
                .addArgument(topTied.size())
                .log();

        return selected;
    }
}
