package com.example.PassDispatch.PassDispatch.dto.order.request;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.States;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateDispatchOrderDTO {
    private String bankOrderRef;
    private Long bankId;
    private Long productId;
    private CustomerType customerType;
    private States destinationState;
    private String recipientName;
    private String recipientPhone;
    private String deliveryAddress;
    private String pincode;
}
