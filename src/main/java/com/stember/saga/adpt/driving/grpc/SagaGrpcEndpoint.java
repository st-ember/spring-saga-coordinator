package com.stember.saga.adpt.driving.grpc;

import com.stember.saga.app.usecase.StartSagaUsecase;
import com.stember.saga.grpc.v1.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
public class SagaGrpcEndpoint extends SagaCoordinatorServiceGrpc.SagaCoordinatorServiceImplBase {
    private final StartSagaUsecase startSagaUsecaseUC;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SagaGrpcEndpoint.class);

    public SagaGrpcEndpoint(StartSagaUsecase startSagaUsecaseUC) {
        this.startSagaUsecaseUC = startSagaUsecaseUC;
    }

    @Override
    public void startSaga(
        StartSagaRequest request,
        StreamObserver<StartSagaResponse> responseObserver) {
        try {
            // Bad requests
            if (request.getCustomerId().isBlank() || request.getItemsList().isEmpty()) {
                responseObserver.onError(
                    Status.INVALID_ARGUMENT
                        .withDescription("customer_id and at least one item are required")
                        .asRuntimeException()
                );
                return;
            }

            // Execute usecase
            StartSagaUsecase.SagaExecutionResult result = startSagaUsecaseUC.execute(
                new StartSagaUsecase.StartSagaCommand(
                    request.getIdempotencyKey(),
                    request.getCustomerId(),
                    request.getItemsList(),
                    request.getTotalAmountCents(),
                    request.getCurrency(),
                    request.getShippingAddress()
                )
            );

            // Build response
            StartSagaResponse response = StartSagaResponse.newBuilder()
                .setSagaId(result.sagaID())
                .setStatus(toProtoStatus(result.status()))
                .setFailureReason(result.failureReason())
                .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(
                Status.INVALID_ARGUMENT
                    .withDescription(ex.getMessage())
                    .asRuntimeException()
            );
        } catch (Exception ex) {
            log.error("Failed to start order saga for idempotencyKey={}", request.getIdempotencyKey(), ex);
            responseObserver.onError(
                Status.INTERNAL
                    .withDescription("Failed to start order saga: " + ex.getMessage())
                    .asRuntimeException());
        }
    }

    // Helpers
    private StartSagaStatus toProtoStatus(com.stember.saga.domain.StartSagaStatus status) {
        if (status == com.stember.saga.domain.StartSagaStatus.STARTED_PROCESSING) {
            return StartSagaStatus.SAGA_STATUS_PROCESSING;
        }

        return StartSagaStatus.SAGA_STATUS_FAILED;
    }


}
