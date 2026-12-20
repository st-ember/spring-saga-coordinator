package com.stember.saga.adpt.driven.repo;

import com.stember.saga.app.port.repo.OrderItemRepo;
import com.stember.saga.domain.OrderItem;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

public class PostgresOrderItemRepo implements OrderItemRepo {
    private final JdbcTemplate jdbcTemplate;

    public PostgresOrderItemRepo(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(OrderItem orderItem) {
        String sql = """
                INSERT INTO order_items(
                    order_id, sku_id, quantity, created_at
                ) VALUES (?, ?, ?, ?)
                """;

        this.jdbcTemplate.update(
                sql,
                orderItem.orderID(),
                orderItem.skuID(),
                orderItem.quantity(),
                Timestamp.from(Instant.now())
        );
    }

    @Override
    public void batchSave(List<OrderItem> orderItems) {
        if (orderItems == null || orderItems.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO order_items(
                    order_id, sku_id, quantity, created_at
                ) VALUES (?, ?, ?, ?)
                """;

        Timestamp now = Timestamp.from(Instant.now());
        this.jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(PreparedStatement ps, int i) throws SQLException {
                        OrderItem item = orderItems.get(i);
                        ps.setString(1, item.orderID());
                        ps.setString(2, item.skuID());
                        ps.setInt(3, item.quantity());
                        ps.setTimestamp(4, now);
                    }

                    @Override
                    public int getBatchSize() {
                        return orderItems.size();
                    }
                }
        );
    }

    @Override
    public List<OrderItem> findListByOrderID(String orderID) {
        String sql = """
                SELECT order_id, sku_id, quantity
                FROM order_items
                WHERE order_id = ?
                """;

        return this.jdbcTemplate.query(sql, rowMapper(), orderID);
    }

    private RowMapper<OrderItem> rowMapper() {
        return(rs, rowNum) -> new OrderItem(
                rs.getString("order_id"),
                rs.getString("sku_id"),
                rs.getInt("quantity")
        );
    }
}
