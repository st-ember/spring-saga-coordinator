package com.stember.saga.domain;

public enum SagaStatus {
    STARTED,
    CREATING_ORDER,
    ABORTED,
    ORDER_CREATED,
    INVENTORY_RESERVED,
    CHARGING_PAYMENT,
    PAYMENT_CHARGED,
    // After successful shipment scheduling, mark as completed
    COMPLETED,
    ATTEMPTED_ORDER_ROLLBACK,
    ATTEMPTED_INVENTORY_ROLLBACK,
    COMPENSATING_PAYMENT,
    ATTEMPTED_PAYMENT_ROLLBACK,
    // As there are no steps after shipment, no need to compensate shipment
    FULLY_COMPENSATED,
    PARTIALLY_COMPENSATED
}
