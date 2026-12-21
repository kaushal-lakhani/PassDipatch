package com.example.PassDispatch.PassDispatch.dto.dispachter.response;

import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import com.example.PassDispatch.PassDispatch.entity.States;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GetDispatcherDTO {
    private Long dispatcherId;
    private String name;
    private String email;
    private Set<DispatcherServices> servicesOffered;
    private Set<States> serviceableStates;
    private BigDecimal avgOrderCost;
}
