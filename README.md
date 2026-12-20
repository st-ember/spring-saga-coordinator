# Saga Coordinator

Coordinates synchronous gRPC calls across **Order**, **Inventory**, **Payment**, and **Shipping** while persisting its own saga state.

## Architecture & Flow

```text
                   Load Balancer / Client
                             │
                             │ 1. StartOrderSaga (gRPC)
                             ▼
 ┌─────────────────────────────────────────────────────────┐
 │                    Saga Coordinator                     │
 │           (gRPC Server + gRPC Client + State)           │
 └───┬───────────────┬───────────────┬───────────────┬─────┘
     │               │               │               │
2.RPC│        3. RPC │        4. RPC │        5. RPC │
(req/│resp)     (req/│resp)     (req/│resp)     (req/│resp)
     ▼               ▼               ▼               ▼
┌───────────┐   ┌───────────┐   ┌───────────┐   ┌───────────┐
│   Order   │   │ Inventory │   │  Payment  │   │  Shipping │
│  Service  │   │  Service  │   │  Service  │   │  Service  │
└───────────┘   └───────────┘   └───────────┘   └───────────┘
```

### Saga Execution Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Client as Load Balancer / Client
    participant SC as Saga Coordinator
    participant O as Order Service
    participant I as Inventory Service
    participant P as Payment Service
    participant S as Shipping Service

    Client->>SC: StartOrderSaga (gRPC)
    activate SC
    Note over SC: Persist State (STARTED)

    SC->>O: 1. Create Order (gRPC)
    O-->>SC: Order Created (Success / Fail)
    Note over SC: Persist State (ORDER_CREATED)

    SC->>I: 2. Reserve Stock (gRPC)
    I-->>SC: Stock Reserved (Success / Fail)
    Note over SC: Persist State (INVENTORY_RESERVED)

    SC->>P: 3. Process Payment (gRPC)
    P-->>SC: Payment Processed (Success / Fail)
    Note over SC: Persist State (PAYMENT_COMPLETED)

    SC->>S: 4. Schedule Shipping (gRPC)
    S-->>SC: Shipping Scheduled (Success / Fail)
    Note over SC: Persist State (COMPLETED)

    SC-->>Client: Saga Completed (or Trigger Compensations on Failure)
    deactivate SC
```