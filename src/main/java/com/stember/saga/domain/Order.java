package com.stember.saga.domain;

import java.time.Instant;

public record Order(
    String orderID,
    String sagaID,
    long totalAmountCents,
    String currency,
    String shippingAddress,
    Instant createdAt) {
}
