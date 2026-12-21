package com.example.PassDispatch.PassDispatch.integration.dispatcher.dto;

import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TrackingStatusResponse {
    private String trackingId;
    private OrderStatus status;
    private String remarks;
}
