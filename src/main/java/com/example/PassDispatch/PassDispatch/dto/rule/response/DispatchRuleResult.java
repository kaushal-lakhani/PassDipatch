package com.example.PassDispatch.PassDispatch.dto.rule.response;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DispatchRuleResult {
    private Dispatcher dispatcher;
    private DispatcherServices serviceType;
    private boolean bankSpecific;
}
