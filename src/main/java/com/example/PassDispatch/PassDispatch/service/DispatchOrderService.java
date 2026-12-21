package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.order.request.CreateDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.dto.order.response.GetDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.TrackingStatusResponse;

public interface DispatchOrderService {
    GetDispatchOrderDTO createAndDispatchOrder(CreateDispatchOrderDTO dto);

    ResponseListDTO getAllOrders(int pageNo, int pageSize);

    GetDispatchOrderDTO getOrder(Long id);

    TrackingStatusResponse trackOrder(Long id);

    GetDispatchOrderDTO retryDispatch(Long id);

    GetDispatchOrderDTO cancelOrder(Long id);

    void verifyOrderOwnership(Long orderId, String bankCode);
}
