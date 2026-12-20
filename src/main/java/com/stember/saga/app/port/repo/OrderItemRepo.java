package com.stember.saga.app.port.repo;

import com.stember.saga.domain.OrderItem;

import java.util.List;

public interface OrderItemRepo {
    void save(OrderItem orderItem);
    void batchSave(List<OrderItem> orderItems);
    List<OrderItem> findListByOrderID(String orderID);
}
