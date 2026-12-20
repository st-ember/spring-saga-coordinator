DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS saga_actions;
DROP TABLE IF EXISTS saga_states;
DROP TYPE IF EXISTS saga_action;
DROP TYPE IF EXISTS saga_status;

CREATE TYPE saga_status AS ENUM(
    'STARTED',
    'ABORTED',
    'CREATING_ORDER',
    'ORDER_CREATED',
    'RESERVING_INVENTORY',
    'INVENTORY_RESERVED',
    'CHARGING_PAYMENT',
    'PAYMENT_CHARGED',
    'SCHEDULING_SHIPMENT',
    -- After successful shipment scheduling, mark as completed
    'COMPLETED',
    'ATTEMPTED_ORDER_ROLLBACK',
    'ATTEMPTED_INVENTORY_ROLLBACK',
    'COMPENSATING_PAYMENT',
    'ATTEMPTED_PAYMENT_ROLLBACK',
    -- As there are no steps after shipment, no need to compensate shipment
    'FULLY_COMPENSATED',
    'PARTIALLY_COMPENSATED'
);

CREATE TABLE IF NOT EXISTS saga_states(
    saga_id VARCHAR PRIMARY KEY,
    idempotency_key VARCHAR NOT NULL UNIQUE,
    customer_id VARCHAR,
    order_id VARCHAR,
    reservation_id VARCHAR,
    payment_id VARCHAR,
    shipment_id VARCHAR,
    status saga_status NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TYPE saga_action AS ENUM(
    'CREATE_SAGA',
    'CREATE_ORDER',
    'RESERVE_INVENTORY',
    'CHARGE_PAYMENT',
    'SCHEDULE_SHIPMENT',
    'COMPENSATE_ORDER',
    'COMPENSATE_INVENTORY',
    'COMPENSATE_PAYMENT'
);

CREATE TABLE IF NOT EXISTS saga_actions(
    action_id VARCHAR PRIMARY KEY,
    saga_id VARCHAR NOT NULL REFERENCES saga_states(saga_id),
    action saga_action NOT NULL,
    success BOOLEAN NOT NULL,
    failure_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS orders(
    order_id VARCHAR PRIMARY KEY,
    saga_id VARCHAR NOT NULL UNIQUE REFERENCES saga_states(saga_id),
    total_amount_cents BIGINT NOT NULL CHECK(total_amount_cents >= 0),
    currency VARCHAR NOT NULL,
    shipping_address VARCHAR NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS order_items(
    order_id VARCHAR NOT NULL REFERENCES orders(order_id),
    sku_id VARCHAR NOT NULL,
    quantity INT NOT NULL CHECK(quantity > 0),
    created_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (order_id, sku_id)
);