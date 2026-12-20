package com.stember.saga.app.port.repo;

public interface UnitOfWork {
    <T> T runInTransaction(TransactionalOperation<T> operation);

    @FunctionalInterface
    interface TransactionalOperation<T> {
        T execute();
    }
}
