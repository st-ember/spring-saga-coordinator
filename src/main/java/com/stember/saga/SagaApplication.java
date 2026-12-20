package com.stember.saga;

import com.stember.saga.adpt.driven.grpc.CreateOrderClient;
import com.stember.saga.adpt.driven.repo.*;
import com.stember.saga.adpt.driving.worker.CreateOrderWorkerPool;
import com.stember.saga.app.port.grpc.CreateOrderPort;
import com.stember.saga.app.port.repo.*;
import com.stember.saga.app.usecase.CreateOrderUsecase;
import com.stember.saga.domain.OrderItem;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@SpringBootApplication
public class SagaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SagaApplication.class, args);
    }

    // gRPC channel
    @Bean(destroyMethod = "shutdown")
    public ManagedChannel orderChannel(
        @Value("${order.service.host:localhost}") String host,
        @Value("${order.service.port:9091}") int port) {
        return ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
    }

    // gRPC Driven Adapter (Client)
    @Bean
    public CreateOrderPort createOrderPort(
            ManagedChannel orderChannel,
            @Value("${order.service.deadline-ms:5000}") long deadlineMs) {
        return new CreateOrderClient(orderChannel, deadlineMs);
    }

    // DB Driven Adapters
    @Bean
    public ActionRepo actionRepo(JdbcTemplate jdbcTemplate) {
        return new PostgresActionRepo(jdbcTemplate);
    }

    @Bean
    public StateRepo stateRepo(JdbcTemplate jdbcTemplate) {
        return new PostgresStateRepo(jdbcTemplate);
    }

    @Bean
    public OrderRepo orderRepo(JdbcTemplate jdbcTemplate) {
        return new PostgresOrderRepo(jdbcTemplate);
    }

    @Bean
    public OrderItemRepo orderItemRepo(JdbcTemplate jdbcTemplate) {
        return new PostgresOrderItemRepo(jdbcTemplate);
    }

    @Bean
    public UnitOfWork unitOfWork(PlatformTransactionManager transactionManager) {
        return new SpringUnitOfWork(transactionManager);
    }

    // Create Order Usecase
    @Bean
    public CreateOrderUsecase createOrderUsecase(
            ActionRepo actionRepo,
            StateRepo stateRepo,
            OrderRepo orderRepo,
            OrderItemRepo orderItemRepo,
            UnitOfWork unitOfWork,
            CreateOrderPort createOrderPort) {
        return  new CreateOrderUsecase(actionRepo, stateRepo, orderRepo, orderItemRepo, unitOfWork, createOrderPort);
    }

    // Worker pool with Spring Lifecycle management
    @Bean
    public SmartLifecycle workerPoolLifecycle(
            StateRepo stateRepo,
            CreateOrderUsecase createOrderUsecase,
            @Value("${worker.pool.size:5}") int workerLimit,
            @Value("${worker.pool.batch-size:10}") int batchSize,
            @Value("${worker.pool.poll-interval-ms:1000}") long pollIntervalMs) {
        CreateOrderWorkerPool pool = new CreateOrderWorkerPool(stateRepo, createOrderUsecase, workerLimit, batchSize);

        return new SmartLifecycle() {
            private volatile boolean running = false;
            @Override
            public void start() {
                pool.start(pollIntervalMs);
                running = true;
            }

            @Override
            public void stop() {
                pool.shutdown();
                running = false;
            }

            @Override
            public boolean isRunning() {
                return running;
            }
        };
    }
}
