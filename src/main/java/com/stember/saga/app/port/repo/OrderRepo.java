package com.stember.saga.app.port.repo;

import com.stember.saga.domain.Order;

import java.util.List;

public interface OrderRepo {
    void save(Order order);
    Order findByOrderID(String orderID);
}
