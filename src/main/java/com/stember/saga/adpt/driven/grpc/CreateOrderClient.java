package com.stember.saga.adpt.driven.grpc;

import com.stember.saga.app.port.grpc.CreateOrderPort;
import com.stember.saga.domain.OrderItem;
import com.stember.saga.grpc.v1.CreateOrderRequest;
import com.stember.saga.grpc.v1.CreateOrderResponse;
import com.stember.saga.grpc.v1.OrderServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class CreateOrderClient implements CreateOrderPort {
    private final OrderServiceGrpc.OrderServiceBlockingStub blockingStub;
    private final long deadlineMillis;

    public CreateOrderClient(ManagedChannel channel, long deadlineMillis) {
        this.blockingStub = OrderServiceGrpc.newBlockingStub(channel);
        this.deadlineMillis = deadlineMillis;
    }

    @Override
    public CreateOrderPort.CreateOrderResult createOrder(
            String sagaID,
            String idempotencyKey,
            List<OrderItem> items,
            String orderID,
            String customerID,
            long totalAmountCents,
            String currency,
            String shippingAddress) {
        CreateOrderRequest request = CreateOrderRequest.newBuilder()
                .setSagaId(sagaID)
                .setOrderId(orderID)
                .setCustomerId(customerID)
                .setIdempotencyKey(idempotencyKey)
                .addAllItems(toGrpc(items))
                .setTotalAmountCents(totalAmountCents)
                .setCurrency(currency)
                .setShippingAddress(shippingAddress)
                .build();

        try {
            CreateOrderResponse response = blockingStub
                    .withDeadlineAfter(deadlineMillis, TimeUnit.MILLISECONDS)
                    .createOrder(request);

            return new CreateOrderPort.CreateOrderResult(response.getSuccess(), response.getErrorCode(), response.getErrorMessage());
        } catch (StatusRuntimeException ex) {
            throw new IllegalStateException(
                    "Failed to create order for saga " + sagaID + ": " + ex.getStatus(), ex);
        }
    }

    private List<com.stember.saga.grpc.v1.OrderItem> toGrpc(List<OrderItem> items) {
        List<com.stember.saga.grpc.v1.OrderItem> grpcItems = new ArrayList<>();
        for (OrderItem item: items) {
            com.stember.saga.grpc.v1.OrderItem grpcItem = com.stember.saga.grpc.v1.OrderItem.newBuilder()
                    .setSkuId(item.skuID())
                    .setQuantity(item.quantity())
                    .build();
            grpcItems.add(grpcItem);
        }

        return grpcItems;
    }
}
