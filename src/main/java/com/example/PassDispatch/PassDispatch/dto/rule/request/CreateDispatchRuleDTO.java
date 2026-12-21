package com.example.PassDispatch.PassDispatch.dto.rule.request;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateDispatchRuleDTO {
    @NotNull(message = "Customer type is required")
    private CustomerType customerType;

    @NotNull(message = "Service type is required")
    private DispatcherServices serviceType;

    private Long preferredDispatcherId;

    @Min(value = 1, message = "Priority must be at least 1")
    private Integer priority;
}
