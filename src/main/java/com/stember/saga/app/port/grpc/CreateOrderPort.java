package com.stember.saga.app.port.grpc;

import com.stember.saga.domain.OrderItem;

import java.util.List;

public interface CreateOrderPort {
    CreateOrderResult createOrder(
            String sagaID,
            String idempotencyKey,
            List<OrderItem> items,
            String orderID,
            String customerID,
            long totalAmountCents,
            String currency,
            String shippingAddress);

    record CreateOrderResult (
            boolean success,
            String errorCode,
            String errorMessage
    ) {}
}
