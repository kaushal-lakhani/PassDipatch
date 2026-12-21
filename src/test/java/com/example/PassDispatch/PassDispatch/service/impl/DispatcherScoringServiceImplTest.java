package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.service.scoring.ActiveLoadScoringFactor;
import com.example.PassDispatch.PassDispatch.service.scoring.CostScoringFactor;
import com.example.PassDispatch.PassDispatch.service.scoring.DeliverySpeedScoringFactor;
import com.example.PassDispatch.PassDispatch.service.scoring.SuccessRateScoringFactor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispatcherScoringServiceImplTest {

    @Mock
    private DispatchOrderRepository dispatchOrderRepository;

    private DispatcherScoringServiceImpl scoringService;

    @BeforeEach
    void setUp() {
        scoringService = new DispatcherScoringServiceImpl(
                List.of(
                        new CostScoringFactor(),
                        new DeliverySpeedScoringFactor(),
                        new SuccessRateScoringFactor(dispatchOrderRepository),
                        new ActiveLoadScoringFactor(dispatchOrderRepository)
                ),
                dispatchOrderRepository
        );
    }

    @Test
    void selectsBestScoredDispatcherBasedOnCostAndDeliverySpeed() {
        Dispatcher cheapFast = dispatcher(1L, "CheapFast", new BigDecimal("30.00"));
        Dispatcher priceySlow = dispatcher(2L, "PriceySlow", new BigDecimal("90.00"));

        when(dispatchOrderRepository.getAverageDeliveryDaysByDispatcher(1L)).thenReturn(1.5);
        when(dispatchOrderRepository.getAverageDeliveryDaysByDispatcher(2L)).thenReturn(4.5);
        when(dispatchOrderRepository.countByDispatcherDispatcherIdAndStatusIn(any(), any())).thenReturn(0L);

        Dispatcher selected = scoringService.selectBestDispatcher(List.of(priceySlow, cheapFast));

        assertEquals(1L, selected.getDispatcherId());
    }

    @Test
    void choosesOneCandidateWhenScoresAreTied() {
        Dispatcher d1 = dispatcher(1L, "D1", new BigDecimal("50.00"));
        Dispatcher d2 = dispatcher(2L, "D2", new BigDecimal("50.00"));

        when(dispatchOrderRepository.getAverageDeliveryDaysByDispatcher(1L)).thenReturn(2.0);
        when(dispatchOrderRepository.getAverageDeliveryDaysByDispatcher(2L)).thenReturn(2.0);
        when(dispatchOrderRepository.countByDispatcherDispatcherIdAndStatusIn(eq(1L), any())).thenReturn(0L);
        when(dispatchOrderRepository.countByDispatcherDispatcherIdAndStatusIn(eq(2L), any())).thenReturn(0L);

        Dispatcher selected = scoringService.selectBestDispatcher(List.of(d1, d2));

        assertTrue(Set.of(1L, 2L).contains(selected.getDispatcherId()));
    }

    private Dispatcher dispatcher(Long id, String name, BigDecimal cost) {
        Dispatcher d = new Dispatcher();
        d.setDispatcherId(id);
        d.setName(name);
        d.setAvgOrderCost(cost);
        d.setActive(true);
        return d;
    }
}
