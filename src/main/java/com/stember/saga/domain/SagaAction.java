package com.stember.saga.domain;

import java.time.Instant;
import java.util.Objects;

import static com.stember.saga.domain.DomainGuard.requireNonBlank;

public record SagaAction(
        String actionID,
        String sagaID,
        Action sagaAction,
        boolean success,
        String failureReason,
        Instant createdAt) {

    public SagaAction {
        actionID = requireNonBlank(actionID, "actionID");
        sagaID = requireNonBlank(sagaID, "sagaID");
        sagaAction = sagaAction;
        failureReason = success ? "" : requireNonBlank(failureReason, "failureReason");
        createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public static SagaAction rehydrate(
            String actionID,
            String sagaID,
            Action sagaAction,
            boolean success,
            String failureReason,
            Instant createdAt) {
        return new SagaAction(actionID, sagaID, sagaAction, success, failureReason, createdAt);
    }
}