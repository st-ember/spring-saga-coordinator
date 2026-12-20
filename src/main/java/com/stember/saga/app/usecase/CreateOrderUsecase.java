package com.stember.saga.app.usecase;

import com.stember.saga.app.port.grpc.CreateOrderPort;
import com.stember.saga.app.port.repo.*;
import com.stember.saga.domain.*;

import java.util.List;
import java.util.UUID;
import java.time.Instant;

public class CreateOrderUsecase {
    private final ActionRepo actionRepo;
    private final StateRepo stateRepo;
    private final OrderRepo orderRepo;
    private final OrderItemRepo orderItemRepo;
    private final UnitOfWork unitOfWork;
    private final CreateOrderPort client;

    public CreateOrderUsecase(
            ActionRepo actionRepo,
            StateRepo stateRepo,
            OrderRepo orderRepo,
            OrderItemRepo orderItemRepo,
            UnitOfWork unitOfWork,
            CreateOrderPort client) {
        this.actionRepo = actionRepo;
        this.stateRepo = stateRepo;
        this.orderRepo = orderRepo;
        this.orderItemRepo = orderItemRepo;
        this.unitOfWork = unitOfWork;
        this.client = client;
    }

    public void execute(String sagaID) {
        SagaState state = this.stateRepo.findBySagaID(sagaID);

        String orderID = state.getOrderID();
        Order order = this.orderRepo.findByOrderID(orderID);
        List<OrderItem> items = this.orderItemRepo.findListByOrderID(orderID);

        CreateOrderPort.CreateOrderResult result = this.client.createOrder(
            sagaID,
            state.getIdempotencyKey(),
            items,
            state.getOrderID(),
            state.getCustomerID(),
            order.totalAmountCents(),
            order.currency(),
            order.shippingAddress()
        );

        SagaAction action;
        String actionID = UUID.randomUUID().toString();
        if (result.success()) {
            state.markAsOrderCreated();
            action = new SagaAction(
                actionID,
                sagaID,
                Action.CREATE_ORDER,
                true,
                "",
                Instant.now()
            );
        } else {
            state.markAsAborted();
            action = new SagaAction(
                actionID,
                sagaID,
                Action.CREATE_ORDER,
                false,
                result.errorMessage() == null || result.errorMessage().isBlank()
                        ?  "Unknown error"
                        : result.errorMessage(),
                Instant.now()
            );
        }

        unitOfWork.runInTransaction(() -> {
            stateRepo.save(state);
            actionRepo.save(action);
            return null;
        });
    }
}
