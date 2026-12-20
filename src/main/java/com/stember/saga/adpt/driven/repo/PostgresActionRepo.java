package com.stember.saga.adpt.driven.repo;

import com.stember.saga.app.port.repo.ActionRepo;
import com.stember.saga.domain.Action;
import com.stember.saga.domain.SagaAction;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class PostgresActionRepo implements ActionRepo {
    private final JdbcTemplate jdbcTemplate;

    public PostgresActionRepo(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(SagaAction action) {
        String sql = """
                INSERT INTO saga_actions (
                    action_id, saga_id, action, success, failure_reason, created_at
                ) VALUES (?, ?, ?::saga_action, ?, ?, ?)
                """;

        OffsetDateTime createdAt = action.createdAt() != null
                ? action.createdAt().atOffset(ZoneOffset.UTC)
                : null;

        String actionName = action.sagaAction() != null
                ? action.sagaAction().name()
                : null;

        jdbcTemplate.update(
                sql,
                action.actionID(),
                action.sagaID(),
                actionName,
                action.success(),
                action.failureReason(),
                createdAt);
    }

    @Override
    public List<SagaAction> findListBySagaID(String sagaID) {
        String sql = """
                SELECT action_id, saga_id, action, success, failure_reason, created_at
                FROM saga_actions
                WHERE saga_id = ?
                ORDER BY created_at
                """;

        return this.jdbcTemplate.query(sql, rowMapper(), sagaID);
    }

    private RowMapper<SagaAction> rowMapper() {
        return (rs, rowNum) -> new SagaAction(
                rs.getString("action_id"),
                rs.getString("saga_id"),
                Action.valueOf(rs.getString("action")),
                rs.getBoolean("success"),
                rs.getString("failure_reason"),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
