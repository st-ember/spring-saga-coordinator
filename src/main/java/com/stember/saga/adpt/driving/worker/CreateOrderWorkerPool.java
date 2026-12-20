package com.stember.saga.adpt.driving.worker;

import com.stember.saga.app.port.repo.StateRepo;
import com.stember.saga.app.usecase.CreateOrderUsecase;

import java.util.List;
import java.util.concurrent.*;

public class CreateOrderWorkerPool {
    private final StateRepo stateRepo;
    private final CreateOrderUsecase createOrderUsecase;
    private final ExecutorService workerPool;
    private final ScheduledExecutorService pollScheduler;
    private final int batchSize;

    public CreateOrderWorkerPool(
            StateRepo stateRepo,
            CreateOrderUsecase createOrderUsecase,
            int workerLimit,
            int batchSize
    ) {
        this.stateRepo = stateRepo;
        this.createOrderUsecase = createOrderUsecase;
        this.batchSize = batchSize;
        this.workerPool = Executors.newFixedThreadPool(workerLimit);
        this.pollScheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public void start(long pollIntervalMillis) {
        pollScheduler.scheduleWithFixedDelay(this::pollOnce, 0, pollIntervalMillis, TimeUnit.MILLISECONDS);
    }

    private void pollOnce() {
        List<String> sagaIDs = stateRepo.claimStartedSagaIDs(this.batchSize);
        for (String sagaID : sagaIDs) {
            try {
                workerPool.submit(() -> this.createOrderUsecase.execute(sagaID));
            } catch (RejectedExecutionException ex) {
                this.stateRepo.resetToStarted(sagaID);
            }
        }
    }

    public void shutdown() {
        pollScheduler.shutdown();
        workerPool.shutdown();
        try {
            if (!workerPool.awaitTermination(15, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
            }
            if (!pollScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                pollScheduler.shutdownNow();
            }
        } catch (InterruptedException ex) {
            workerPool.shutdownNow();
            pollScheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
