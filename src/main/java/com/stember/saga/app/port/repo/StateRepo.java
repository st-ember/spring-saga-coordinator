package com.stember.saga.app.port.repo;

import com.stember.saga.domain.SagaState;

import java.util.List;

public interface StateRepo {
    void save(SagaState state);
    SagaState findBySagaID(String sagaID);
    List<String> claimStartedSagaIDs(int batchSize);
    void resetToStarted(String sagaID);
}
