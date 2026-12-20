package com.stember.saga.adpt.driven.repo;

import com.stember.saga.app.port.repo.OrderRepo;
import com.stember.saga.domain.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Time;
import java.sql.Timestamp;

public class PostgresOrderRepo implements OrderRepo {
    private final JdbcTemplate jdbcTemplate;

    public PostgresOrderRepo(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(Order order) {
        String sql = """
                INSERT INTO orders(
                    order_id, saga_id, total_amount_cents, currency, shipping_address, created_at
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;

        this.jdbcTemplate.update(
                sql,
                order.orderID(),
                order.sagaID(),
                order.totalAmountCents(),
                order.currency(),
                order.shippingAddress(),
                Timestamp.from(order.createdAt())
        );
    }

    public Order findByOrderID(String orderID) {
        String sql = """
                SELECT order_id, saga_id, total_amount_cents, currency, shipping_address, created_at
                FROM orders
                WHERE order_id = ?
                """;

        return this.jdbcTemplate.queryForObject(sql, rowMapper(), orderID);
    }

    private RowMapper<Order> rowMapper() {
        return(rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");

                return new Order(
                rs.getString("order_id"),
                rs.getString("saga_id"),
                rs.getLong("total_amount_cents"),
                rs.getString("currency"),
                rs.getString("shipping_address"),
                createdAt != null ? createdAt.toInstant() : null);
        };
    }
}
