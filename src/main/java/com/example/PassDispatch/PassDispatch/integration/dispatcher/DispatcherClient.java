package com.example.PassDispatch.PassDispatch.integration.dispatcher;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.CancelDispatchResponse;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.DispatchResponse;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.TrackingStatusResponse;

public interface DispatcherClient {

    boolean supports(Dispatcher dispatcher);

    DispatchResponse dispatch(DispatchOrder order, Dispatcher dispatcher);

    TrackingStatusResponse track(String trackingId, Dispatcher dispatcher);

    CancelDispatchResponse cancel(String trackingId, Dispatcher dispatcher);
}
