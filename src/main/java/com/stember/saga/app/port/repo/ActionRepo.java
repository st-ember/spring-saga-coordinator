package com.stember.saga.app.port.repo;

import com.stember.saga.domain.SagaAction;

import java.util.List;

public interface ActionRepo {
    void save(SagaAction action);
    List<SagaAction> findListBySagaID(String sagaID);
}
