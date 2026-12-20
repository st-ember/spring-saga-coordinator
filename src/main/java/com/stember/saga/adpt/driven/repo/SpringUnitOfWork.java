package com.stember.saga.adpt.driven.repo;

import com.stember.saga.app.port.repo.UnitOfWork;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class SpringUnitOfWork implements UnitOfWork {
    private final TransactionTemplate transactionTemplate;

    public SpringUnitOfWork(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T runInTransaction(TransactionalOperation<T> operation) {
        return transactionTemplate.execute(status -> operation.execute());
    }
}
