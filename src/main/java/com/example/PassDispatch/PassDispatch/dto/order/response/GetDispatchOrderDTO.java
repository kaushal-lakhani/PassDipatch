package com.example.PassDispatch.PassDispatch.dto.order.response;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.entity.States;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GetDispatchOrderDTO {
    private Long orderId;
    private String bankOrderRef;
    private Long bankId;
    private String bankCode;
    private Long productId;
    private String productCode;
    private Long dispatcherId;
    private String dispatcherName;
    private DispatcherServices serviceType;
    private States destinationState;
    private CustomerType customerType;
    private String recipientName;
    private String recipientPhone;
    private String deliveryAddress;
    private String pincode;
    private OrderStatus status;
    private String trackingId;
    private String trackingUrl;
    private String failureReason;
    private int retryCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime dispatchedAt;
    private LocalDateTime deliveredOn;
}
