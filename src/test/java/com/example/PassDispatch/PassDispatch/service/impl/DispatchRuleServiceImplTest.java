package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.rule.response.DispatchRuleResult;
import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatchRule;
import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import com.example.PassDispatch.PassDispatch.entity.States;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.repository.DispatchRuleRepository;
import com.example.PassDispatch.PassDispatch.repository.DispatcherRepository;
import com.example.PassDispatch.PassDispatch.service.DispatcherScoringService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispatchRuleServiceImplTest {

    @Mock
    private DispatchRuleRepository dispatchRuleRepository;

    @Mock
    private BankRepository bankRepository;

    @Mock
    private DispatcherRepository dispatcherRepository;

    @Mock
    private DispatcherScoringService dispatcherScoringService;

    @InjectMocks
    private DispatchRuleServiceImpl dispatchRuleService;

    @Test
    void usesBankSpecificRuleWhenConfigured() {
        DispatchRule rule = new DispatchRule();
        rule.setRuleId(10L);
        rule.setCustomerType(CustomerType.HNI);
        rule.setServiceType(DispatcherServices.AIRWAY_EXPRESS);

        Dispatcher d1 = new Dispatcher();
        d1.setDispatcherId(5L);
        d1.setName("ExpressDispatcher");

        when(dispatchRuleRepository.findByBankBankIdAndCustomerTypeAndActiveTrueOrderByPriorityAsc(1L, CustomerType.HNI))
                .thenReturn(List.of(rule));
        when(dispatcherRepository.findByActiveTrueAndServicesOfferedContainingAndServiceableStatesContaining(
                DispatcherServices.AIRWAY_EXPRESS, States.MAHARASHTRA))
                .thenReturn(List.of(d1));
        when(dispatcherScoringService.selectBestDispatcher(List.of(d1))).thenReturn(d1);

        DispatchRuleResult result = dispatchRuleService.resolveDispatch(1L, CustomerType.HNI, States.MAHARASHTRA);

        assertTrue(result.isBankSpecific());
        assertEquals(DispatcherServices.AIRWAY_EXPRESS, result.getServiceType());
        assertEquals(5L, result.getDispatcher().getDispatcherId());
    }

    @Test
    void fallsBackToScoreWhenNoBankOrDefaultRuleExists() {
        Dispatcher d1 = new Dispatcher();
        d1.setDispatcherId(7L);
        d1.setName("ScoredDispatcher");
        d1.setServicesOffered(Set.of(DispatcherServices.SURFACE));

        when(dispatchRuleRepository.findByBankBankIdAndCustomerTypeAndActiveTrueOrderByPriorityAsc(1L, CustomerType.RETAIL))
                .thenReturn(List.of());
        when(dispatchRuleRepository.findByBankIsNullAndCustomerTypeAndActiveTrueOrderByPriorityAsc(CustomerType.RETAIL))
                .thenReturn(List.of());
        when(dispatcherRepository.findByActiveTrueAndServiceableStatesContaining(States.KARNATAKA))
                .thenReturn(List.of(d1));
        when(dispatcherScoringService.selectBestDispatcher(List.of(d1))).thenReturn(d1);

        DispatchRuleResult result = dispatchRuleService.resolveDispatch(1L, CustomerType.RETAIL, States.KARNATAKA);

        assertFalse(result.isBankSpecific());
        assertEquals(7L, result.getDispatcher().getDispatcherId());
        assertEquals(DispatcherServices.SURFACE, result.getServiceType());
    }
}
