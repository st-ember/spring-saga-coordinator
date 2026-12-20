package com.stember.saga.app.usecase;

import com.stember.saga.app.port.repo.*;
import com.stember.saga.domain.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class StartSagaUsecase {
    private final ActionRepo actionRepo;
    private final StateRepo stateRepo;
    private final OrderRepo orderRepo;
    private final OrderItemRepo orderItemRepo;
    private final UnitOfWork unitOfWork;

    public StartSagaUsecase(
            ActionRepo actionRepo,
            StateRepo stateRepo,
            OrderRepo orderRepo,
            OrderItemRepo orderItemRepo,
            UnitOfWork unitOfWork) {
        this.actionRepo = actionRepo;
        this.stateRepo = stateRepo;
        this.orderRepo = orderRepo;
        this.orderItemRepo = orderItemRepo;
        this.unitOfWork = unitOfWork;
    }

    public SagaExecutionResult execute(StartSagaCommand cmd) {
        String sagaID = UUID.randomUUID().toString();
        String orderID = UUID.randomUUID().toString();

        // Construct domain models
        Instant now = Instant.now();
        SagaState state = new SagaState(sagaID, cmd.customerID(), orderID, cmd.idempotencyKey());
        SagaAction action = new SagaAction(UUID.randomUUID().toString(), sagaID, Action.CREATE_SAGA,
                true, "", now);
        Order order = new Order(orderID, sagaID, cmd.totalAmountCents(),
                cmd.currency(), cmd.shippingAddress(), now);

        // Parse order items
        List<OrderItem> items = cmd.items().stream()
                .map(item -> toDomainItem(orderID, item))
                .toList();

        unitOfWork.runInTransaction(() -> {
            stateRepo.save(state);
            actionRepo.save(action);
            orderRepo.save(order);
            orderItemRepo.batchSave(items);
            return null;
        });

        return new SagaExecutionResult(sagaID, orderID, StartSagaStatus.STARTED_PROCESSING, "");
    }

    // Records
    public record StartSagaCommand(
            String idempotencyKey,
            String customerID,
            List<com.stember.saga.grpc.v1.OrderItem> items,
            long totalAmountCents,
            String currency,
            String shippingAddress
    ) {}

    public record SagaExecutionResult(
            String sagaID,
            String orderID,
            StartSagaStatus status,
            String failureReason
    ) {}

    // Helper
    private OrderItem toDomainItem(String orderID, com.stember.saga.grpc.v1.OrderItem item) {
        return new OrderItem(orderID, item.getSkuId(), item.getQuantity());
    }
}
