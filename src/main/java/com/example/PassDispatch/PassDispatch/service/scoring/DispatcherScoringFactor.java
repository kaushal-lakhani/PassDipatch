package com.example.PassDispatch.PassDispatch.service.scoring;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;

import java.util.List;
import java.util.Map;

public interface DispatcherScoringFactor {
    String name();

    double weight();

    double score(Dispatcher candidate, List<Dispatcher> allCandidates, Map<Long, Double> avgDeliveryDaysByDispatcher);
}
