package com.stember.saga.domain;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;

import static com.stember.saga.domain.DomainGuard.requireNonBlank;

public class SagaState {
    private final String sagaID;
    private final String idempotencyKey;
    private final String customerID;
    private final String orderID;
    private final Instant createdAt;

    private String reservationID;
    private String paymentID;
    private String shipmentID;
    private SagaStatus sagaStatus;
    private Instant updatedAt;

    public SagaState(String sagaID, String customerID, String orderID, String idempotencyKey) {
        Instant now = Instant.now();
        this.sagaID = requireNonBlank(sagaID, "sagaID");
        this.idempotencyKey = requireNonBlank(idempotencyKey, "idempotencyKey");
        this.customerID = requireNonBlank(customerID, "requireNonBlank");
        this.orderID = requireNonBlank(orderID, "orderID");
        this.sagaStatus = SagaStatus.STARTED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    private SagaState(
            String sagaID,
            String idempotencyKey,
            String customerID,
            String orderID,
            String reservationID,
            String paymentID,
            String shipmentID,
            SagaStatus sagaStatus,
            Instant createdAt,
            Instant updatedAt) {
        this.sagaID = requireNonBlank(sagaID, "sagaID");
        this.idempotencyKey = requireNonBlank(idempotencyKey, "idempotencyKey");
        this.orderID = requireNonBlank(orderID, "orderID");
        this.customerID = requireNonBlank(customerID, "customerID");
        this.reservationID = reservationID;
        this.paymentID = paymentID;
        this.shipmentID = shipmentID;
        this.sagaStatus = Objects.requireNonNull(sagaStatus, "sagaStatus must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static SagaState rehydrate(
            String sagaID,
            String idempotencyKey,
            String customerID,
            String orderID,
            String reservationID,
            String paymentID,
            String shipmentID,
            SagaStatus sagaStatus,
            Instant createdAt,
            Instant updatedAt) {
        return new SagaState(
                sagaID,
                idempotencyKey,
                customerID,
                orderID,
                reservationID,
                paymentID,
                shipmentID,
                sagaStatus,
                createdAt,
                updatedAt
        );
    }

    // Getters
    public String getSagaID() {
        return sagaID;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getOrderID() {
        return orderID;
    }

    public String getCustomerID() {
        return customerID;
    }

    public String getReservationID() {
        return reservationID;
    }

    public String getPaymentID() {
        return paymentID;
    }

    public String getShipmentID() {
        return shipmentID;
    }

    public SagaStatus getSagaStatus() {
        return sagaStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    // Create order failed
    public void markAsAborted() {
        requireStatus(SagaStatus.ABORTED, SagaStatus.STARTED, SagaStatus.CREATING_ORDER);

        this.sagaStatus = SagaStatus.ABORTED;
        this.updatedAt = Instant.now();
    }

    // Forward steps
    public void markAsOrderCreated() {
        requireStatus(SagaStatus.ORDER_CREATED, SagaStatus.STARTED, SagaStatus.CREATING_ORDER);

        this.sagaStatus = SagaStatus.ORDER_CREATED;
        this.updatedAt = Instant.now();
    }

    public void markAsReserved(String reservationID) {
        requireStatus(SagaStatus.INVENTORY_RESERVED, SagaStatus.ORDER_CREATED);

        this.reservationID = requireNonBlank(reservationID, "reservationID");
        this.sagaStatus = SagaStatus.INVENTORY_RESERVED;
        this.updatedAt = Instant.now();
    }

    public void markAsChargingPayment(String paymentID) {
        requireStatus(SagaStatus.CHARGING_PAYMENT, SagaStatus.INVENTORY_RESERVED);

        this.paymentID = requireNonBlank(paymentID, "paymentID");
        this.sagaStatus = SagaStatus.CHARGING_PAYMENT;
        this.updatedAt = Instant.now();
    }

    public void markAsPaymentCharged() {
        requireStatus(SagaStatus.PAYMENT_CHARGED, SagaStatus.CHARGING_PAYMENT);

        this.sagaStatus = SagaStatus.PAYMENT_CHARGED;
        this.updatedAt = Instant.now();
    }

    public void markAsCompleted(String shipmentID) {
        requireStatus(SagaStatus.COMPLETED, SagaStatus.PAYMENT_CHARGED);

        this.shipmentID = requireNonBlank(shipmentID, "shipmentID");
        this.sagaStatus = SagaStatus.COMPLETED;
        this.updatedAt = Instant.now();
    }

    // Compensating steps
    public void markAsAttemptedOrderRollback() {
        requireStatus(
                SagaStatus.ATTEMPTED_ORDER_ROLLBACK,
                SagaStatus.ATTEMPTED_INVENTORY_ROLLBACK,
                SagaStatus.ORDER_CREATED
        );
        requireNonBlank(this.customerID, "orderID");

        this.sagaStatus = SagaStatus.ATTEMPTED_ORDER_ROLLBACK;
        this.updatedAt = Instant.now();
    }

    public void markAsAttemptedInventoryRollback() {
        requireStatus(
                SagaStatus.ATTEMPTED_INVENTORY_ROLLBACK,
                SagaStatus.ATTEMPTED_PAYMENT_ROLLBACK,
                SagaStatus.INVENTORY_RESERVED
        );
        requireNonBlank(this.reservationID, "reservationID");

        this.sagaStatus = SagaStatus.ATTEMPTED_INVENTORY_ROLLBACK;
        this.updatedAt = Instant.now();
    }

    public void markAsCompensatingPayment() {
        requireStatus(
                SagaStatus.COMPENSATING_PAYMENT,
                SagaStatus.PAYMENT_CHARGED,
                SagaStatus.CHARGING_PAYMENT
        );

        this.sagaStatus = SagaStatus.COMPENSATING_PAYMENT;
        this.updatedAt = Instant.now();
    }

    public void markAsAttemptedPaymentRollback() {
        requireStatus(SagaStatus.ATTEMPTED_PAYMENT_ROLLBACK, SagaStatus.COMPENSATING_PAYMENT);

        this.sagaStatus = SagaStatus.ATTEMPTED_PAYMENT_ROLLBACK;
        this.updatedAt = Instant.now();
    }

    public void markAsFullyCompensated() {
        requireStatus(SagaStatus.FULLY_COMPENSATED, SagaStatus.ATTEMPTED_ORDER_ROLLBACK);

        this.sagaStatus = SagaStatus.FULLY_COMPENSATED;
        this.updatedAt = Instant.now();
    }

    public void markAsPartiallyCompensated() {
        requireStatus(SagaStatus.PARTIALLY_COMPENSATED, SagaStatus.ATTEMPTED_ORDER_ROLLBACK);

        this.sagaStatus = SagaStatus.PARTIALLY_COMPENSATED;
        this.updatedAt = Instant.now();
    }

    // Helper
    private void requireStatus(SagaStatus targetStatus, SagaStatus... allowedCurrentStatuses) {
        for (SagaStatus allowed : allowedCurrentStatuses) {
            if (this.sagaStatus == allowed) {
                return;
            }
        }
        throw new IllegalStateException(
                "Cannot transition saga " + sagaID + " to " + targetStatus + " from status " + sagaStatus);
    }

    public @Nullable Object user() {
        return null;
    }
}
