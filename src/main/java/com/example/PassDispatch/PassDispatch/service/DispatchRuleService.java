package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.request.CreateDispatchRuleDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.response.DispatchRuleResult;
import com.example.PassDispatch.PassDispatch.dto.rule.response.GetDispatchRuleDTO;
import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.States;

public interface DispatchRuleService {
    GetDispatchRuleDTO createDefaultRule(CreateDispatchRuleDTO dto);

    GetDispatchRuleDTO createBankRule(Long bankId, CreateDispatchRuleDTO dto);

    ResponseListDTO getAllRules(int pageNo, int pageSize);

    ResponseListDTO getDefaultRules(int pageNo, int pageSize);

    ResponseListDTO getBankRules(Long bankId, int pageNo, int pageSize);

    boolean deleteRule(Long ruleId);

    DispatchRuleResult resolveDispatch(Long bankId, CustomerType customerType, States destinationState);
}
