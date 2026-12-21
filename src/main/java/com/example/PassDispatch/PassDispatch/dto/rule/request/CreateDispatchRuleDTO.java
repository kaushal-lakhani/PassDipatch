package com.example.PassDispatch.PassDispatch.dto.rule.request;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateDispatchRuleDTO {
    private CustomerType customerType;
    private DispatcherServices serviceType;
    private Long preferredDispatcherId;
    private Integer priority;
}
