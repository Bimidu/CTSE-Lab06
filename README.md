# CTSE Lab 06 – Event-Driven Microservices with Apache Kafka (KRaft Mode)

## Architecture Overview

```
Client (Postman)
      │
      ▼
API Gateway        :8080   (Spring Cloud Gateway)
      │
      ▼
Order Service      :8081   ──► Publishes  ──► Kafka (order-topic)
                                                     │
                                          ┌──────────┴──────────┐
                                          ▼                     ▼
                               Inventory Service :8082   Billing Service :8083
                               (Consumes event,         (Consumes event,
                                updates stock)           generates invoice)
```

## Services

| Service            | Port | Role                               |
|--------------------|------|------------------------------------|
| API Gateway        | 8080 | Routes client requests             |
| Order Service      | 8081 | REST API + Kafka producer          |
| Inventory Service  | 8082 | Kafka consumer – stock management  |
| Billing Service    | 8083 | Kafka consumer – invoice generator |
| Kafka (KRaft)      | 9092 | Message broker (no ZooKeeper)      |

---

## Prerequisites

- Java 17+
- Maven 3.9+
- Docker Desktop (with Docker Compose v2)

---

## Option A – Run Everything in Docker (Recommended)

```bash
# 1. Build all services and start the full stack
docker compose up --build

# 2. Tear down
docker compose down -v
```

All services start after Kafka passes its health check (~30 seconds).

---

## Option B – Run Kafka in Docker, Services Locally

### Step 1 – Start only Kafka
```bash
docker compose up kafka
```

### Step 2 – Start each service in separate terminals
```bash
# Terminal 1
cd order-service && mvn spring-boot:run

# Terminal 2
cd inventory-service && mvn spring-boot:run

# Terminal 3
cd billing-service && mvn spring-boot:run

# Terminal 4
cd api-gateway && mvn spring-boot:run
```

Services connect to `localhost:9092` by default (see `application.yml`).

---

## Testing with Postman

### Create an Order (via API Gateway)
```
POST http://localhost:8080/orders
Content-Type: application/json

{
  "orderId": "ORD-1001",
  "item": "Laptop",
  "quantity": 1
}
```

### Expected Response
```json
{
  "status": "success",
  "message": "Order Created & Event Published to Kafka",
  "orderId": "ORD-1001",
  "item": "Laptop",
  "quantity": 1
}
```

### Verify Event Processing

Watch the Docker logs to see both consumers react:

```bash
docker logs inventory-service --follow
docker logs billing-service   --follow
```

**Inventory Service log output:**
```
📥 [Inventory Service] Received OrderCreated event: {"orderId":"ORD-1001","item":"Laptop","quantity":1}
🔄 [Inventory Service] Processing stock update for OrderId: ORD-1001 | Item: Laptop | Qty: 1
📦 [Inventory Service] Stock updated | Item: Laptop | Before: 50 | After: 49
✅ [Inventory Service] Inventory updated successfully for OrderId: ORD-1001
```

**Billing Service log output:**
```
📥 [Billing Service] Received OrderCreated event: {"orderId":"ORD-1001","item":"Laptop","quantity":1}
🧾 [Billing Service] Invoice Generated:
   ╔══════════════════════════════════════════╗
   ║  Invoice ID  : INV-XXXXXXXX
   ║  Order ID    : ORD-1001
   ║  Item        : Laptop
   ║  Quantity    : 1
   ║  Unit Price  : $999.99
   ║  Total       : $999.99
   ╚══════════════════════════════════════════╝
```

---

## Health Check Endpoints

| URL                                         | Service           |
|---------------------------------------------|-------------------|
| `GET http://localhost:8080/actuator/health`  | API Gateway       |
| `GET http://localhost:8081/orders/health`    | Order Service     |
| `GET http://localhost:8082/inventory/health` | Inventory Service |
| `GET http://localhost:8083/billing/health`   | Billing Service   |

---

## Kafka KRaft Configuration

The Kafka broker runs in **KRaft mode** (no ZooKeeper) using `confluentinc/cp-kafka:7.6.0`.

| Environment Variable              | Value                        | Purpose                        |
|-----------------------------------|------------------------------|--------------------------------|
| `KAFKA_PROCESS_ROLES`             | `broker,controller`          | Combined broker+controller     |
| `KAFKA_NODE_ID`                   | `1`                          | Unique node ID                 |
| `KAFKA_CONTROLLER_QUORUM_VOTERS`  | `1@kafka:9093`               | Quorum voter list              |
| `CLUSTER_ID`                      | `MkU3OEVBNTcwNTJENDM2Qg`    | Fixed cluster identity         |
| `KAFKA_ADVERTISED_LISTENERS`      | `INTERNAL://kafka:29092, EXTERNAL://localhost:9092` | Dual listener |

---

## Project Structure

```
CTSE-Lab06/
├── docker-compose.yml          # Full stack orchestration
├── pom.xml                     # Parent POM (module management)
│
├── api-gateway/                # Spring Cloud Gateway (port 8080)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/.../ApiGatewayApplication.java
│       └── resources/application.yml
│
├── order-service/              # Producer service (port 8081)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/.../
│       ├── controller/OrderController.java
│       ├── model/Order.java
│       ├── kafka/OrderProducer.java
│       └── config/KafkaTopicConfig.java
│
├── inventory-service/          # Consumer – stock updates (port 8082)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/.../
│       └── kafka/InventoryConsumer.java
│
└── billing-service/            # Consumer – invoice generator (port 8083)
    ├── Dockerfile
    ├── pom.xml
    └── src/main/java/.../
        └── kafka/BillingConsumer.java
```

---

## Kafka Topic

| Topic         | Partitions | Replication | Producer          | Consumers                           |
|---------------|-----------|-------------|-------------------|-------------------------------------|
| `order-topic` | 1         | 1           | Order Service     | Inventory Service, Billing Service  |

---

## Sample Postman Requests

### Multiple Orders
```json
{ "orderId": "ORD-1001", "item": "Laptop",  "quantity": 1 }
{ "orderId": "ORD-1002", "item": "Phone",   "quantity": 2 }
{ "orderId": "ORD-1003", "item": "Tablet",  "quantity": 3 }
{ "orderId": "ORD-1004", "item": "Monitor", "quantity": 1 }
```

