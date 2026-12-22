package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.entity.OrderStatus;

public interface WebhookService {
    OrderStatus handleDhlWebhook(byte[] rawPayload, String signature);

    OrderStatus handleBlueDartWebhook(byte[] rawPayload, String signature);
}
