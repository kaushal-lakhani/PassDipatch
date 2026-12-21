package com.example.PassDispatch.PassDispatch.dto.rule.response;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GetDispatchRuleDTO {
    private Long ruleId;
    private Long bankId;
    private CustomerType customerType;
    private DispatcherServices serviceType;
    private Long preferredDispatcherId;
    private int priority;
    private boolean active;
    private LocalDateTime createdAt;
}
