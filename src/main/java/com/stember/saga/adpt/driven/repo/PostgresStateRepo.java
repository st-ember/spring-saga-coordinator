package com.stember.saga.adpt.driven.repo;

import com.stember.saga.app.port.repo.StateRepo;
import com.stember.saga.domain.SagaState;
import com.stember.saga.domain.SagaStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class PostgresStateRepo implements StateRepo {
    private final JdbcTemplate jdbcTemplate;

    public PostgresStateRepo(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(SagaState state) {
        String sql = """
                INSERT INTO saga_states(
                    saga_id, idempotency_key, customer_id, order_id,
                    reservation_id, payment_id, shipment_id,
                    status, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?::saga_status, ?, ?)
                ON CONFLICT (saga_id) DO UPDATE SET
                reservation_id = EXCLUDED.reservation_id,
                payment_id = EXCLUDED.payment_id,
                shipment_id = EXCLUDED.shipment_id,
                status = EXCLUDED.status,
                updated_at = EXCLUDED.updated_at
                """;

        OffsetDateTime createdAt = state.getCreatedAt() != null
                ? state.getCreatedAt().atOffset(ZoneOffset.UTC)
                : null;
        OffsetDateTime updatedAt = state.getUpdatedAt() != null
                ? state.getUpdatedAt().atOffset(ZoneOffset.UTC)
                : null;

        this.jdbcTemplate.update(
                sql,
                state.getSagaID(),
                state.getIdempotencyKey(),
                state.getCustomerID(),
                state.getOrderID(),
                state.getReservationID(),
                state.getPaymentID(),
                state.getShipmentID(),
                state.getSagaStatus().name(),
                createdAt,
                updatedAt
        );
    }

    @Override
    public SagaState findBySagaID(String sagaID) {
        String sql = """
                SELECT saga_id, idempotency_key, customer_id, order_id,
                reservation_id, payment_id, shipment_id,
                status, created_at, updated_at
                FROM saga_states
                WHERE saga_id = ?
                AND status = 'CREATING_ORDER'
                """;

        return this.jdbcTemplate.queryForObject(sql, rowMapper(), sagaID);
    }

    @Override
    public List<String> claimStartedSagaIDs(int batchSize) {
        String sql = """
                WITH claimed AS (
                    SELECT saga_id
                    FROM saga_states
                    WHERE status = 'STARTED'
                    ORDER BY created_at ASC
                    FOR UPDATE SKIP LOCKED
                    LIMIT ?
                )
                UPDATE saga_states s
                SET status = 'CREATING_ORDER'
                FROM claimed
                WHERE s.saga_id = claimed.saga_id
                RETURNING s.saga_id;
                """;

        return this.jdbcTemplate.queryForList(sql, String.class, batchSize);
    }

    @Override
    public void resetToStarted(String sagaID) {
        String sql = """
                UPDATE saga_states
                SET status = 'STARTED'
                WHERE saga_id = ?
                """;

        this.jdbcTemplate.update(sql, sagaID);
    }

    private RowMapper<SagaState> rowMapper() {
        return (rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");
            Timestamp updatedAt = rs.getTimestamp("updated_at");

            return SagaState.rehydrate(
                rs.getString("saga_id"),
                rs.getString("idempotency_key"),
                rs.getString("customer_id"),
                rs.getString("order_id"),
                rs.getString("reservation_id"),
                rs.getString("payment_id"),
                rs.getString("shipment_id"),
                SagaStatus.valueOf(rs.getString("status")),
                createdAt != null ? createdAt.toInstant() : null,
                updatedAt != null ? updatedAt.toInstant() : null
            );
        };
    }
}
