# Multi-Tenant Customer Service

A Spring Boot REST API demonstrating **database-per-tenant** multi-tenancy. Each HTTP request is routed to an isolated PostgreSQL database based on the `X-Tenant-ID` request header.

## Stack

| Layer | Technology |
|---|---|
| Runtime | Java 25 |
| Framework | Spring Boot 4 (Spring MVC + Spring Data JPA) |
| ORM | Hibernate (multi-tenant SPI) |
| Database | PostgreSQL 15 |
| Container | Docker / Docker Compose |

---

## How It Works

Every request goes through this chain:

```
HTTP Request
    │
    ▼
TenantFilter          ← reads X-Tenant-ID header, writes to TenantContext (ThreadLocal)
    │
    ▼
TenantInterceptor     ← rejects requests with no X-Tenant-ID header (HTTP 400)
    │
    ▼
TenantContext         ← ThreadLocal<String> holding the current tenant key
    │
    ▼
MultiTenantDataSource ← AbstractRoutingDataSource, picks DB by TenantContext value
    │
    ├── customer1 ──► customer1_db (PostgreSQL)
    └── customer2 ──► customer2_db (PostgreSQL)
```

Hibernate's `TenantConnectionProvider` and `TenantIdentifierResolver` SPI implementations expose the same routing to the JPA layer.

**Supported tenants:** `customer1`, `customer2` (hardcoded in `DataSourceConfig`).

---

## Prerequisites

- Docker Desktop running
- Java 25 (for running locally without Docker)
- Maven wrapper included (`./mvnw`)

---

## Setup & Run

### 1. Start PostgreSQL

```bash
docker-compose up postgres
```

On first startup, `infra/01-init-tenants.sql` automatically:
- Creates `customer1_db` and `customer2_db`
- Creates the `customers` table in both databases

> **Fresh start required for init scripts to run.**  
> If Postgres was already running without the init script, reset the volume:
> ```bash
> docker-compose down -v
> docker-compose up postgres
> ```

### 2. Run the Application

```bash
./mvnw spring-boot:run
```

App starts on `http://localhost:8080`.  
Hibernate `ddl-auto: update` will create/update the `customers` table on startup.

### 3. Run Everything via Docker Compose

```bash
./mvnw clean package -DskipTests
docker-compose up --build
```

---

## API Reference

### Base URL
```
http://localhost:8080
```

### Headers

| Header | Required | Description |
|---|---|---|
| `X-Tenant-ID` | Yes | Tenant identifier. Must be `customer1` or `customer2`. Missing header returns `400 Bad Request`. |
| `Content-Type` | POST only | Must be `application/json` |

### Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/customers` | Create a customer in the tenant's database |
| `GET` | `/customers` | List all customers in the tenant's database |

---

## curl Commands

### Create a customer (tenant: customer1)

```bash
curl -s -X POST http://localhost:8080/customers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-ID: customer1" \
  -d '{"name":"Alice","email":"alice@customer1.com"}'
```

**Response:**
```json
{"id":1,"name":"Alice","email":"alice@customer1.com"}
```

---

### Create a customer (tenant: customer2)

```bash
curl -s -X POST http://localhost:8080/customers \
  -H "Content-Type: application/json" \
  -H "X-Tenant-ID: customer2" \
  -d '{"name":"Bob","email":"bob@customer2.com"}'
```

**Response:**
```json
{"id":1,"name":"Bob","email":"bob@customer2.com"}
```

---

### List all customers (tenant: customer1)

```bash
curl -s http://localhost:8080/customers \
  -H "X-Tenant-ID: customer1"
```

**Response:**
```json
[{"id":1,"name":"Alice","email":"alice@customer1.com"}]
```

---

### List all customers (tenant: customer2)

```bash
curl -s http://localhost:8080/customers \
  -H "X-Tenant-ID: customer2"
```

**Response:**
```json
[{"id":1,"name":"Bob","email":"bob@customer2.com"}]
```

---

### Verify tenant isolation

Run both GETs back to back — each tenant must only see its own data:

```bash
echo "--- customer1 ---"
curl -s http://localhost:8080/customers -H "X-Tenant-ID: customer1"

echo -e "\n--- customer2 ---"
curl -s http://localhost:8080/customers -H "X-Tenant-ID: customer2"
```

---

### Missing header → 400 Bad Request

```bash
curl -i http://localhost:8080/customers
```

**Response:**
```
HTTP/1.1 400
Content-Length: 0
```

---

## Database Credentials

| Field | Value |
|---|---|
| Host | `localhost` |
| Port | `5432` |
| Username | `postgres` |
| Password | `postgres` |
| Tenant 1 DB | `customer1_db` |
| Tenant 2 DB | `customer2_db` |

### Connect via DBeaver

1. New Connection → PostgreSQL
2. Host: `localhost`, Port: `5432`
3. Database: `customer1_db` (or `customer2_db`)
4. Username / Password: `postgres` / `postgres`
5. Verify isolation: `SELECT * FROM customers;` in each connection

---

## Project Structure

```
src/main/java/com/sudarshan/multi_tenant_customer/
├── config/
│   ├── DataSourceConfig.java       # Registers customer1 and customer2 DataSources
│   ├── MultiTenantDataSource.java  # AbstractRoutingDataSource → reads TenantContext
│   ├── TenantContext.java          # ThreadLocal holding current tenant key
│   ├── TenantFilter.java           # Servlet filter: sets TenantContext from header
│   └── WebMvcConfig.java           # Registers TenantInterceptor as MVC interceptor
├── tenant/
│   ├── TenantInterceptor.java      # Rejects requests missing X-Tenant-ID (400)
└── customer/
    ├── controller/CustomerController.java
    ├── service/CustomerService.java
    ├── repository/CustomerRepository.java
    └── model/Customer.java
infra/
└── 01-init-tenants.sql             # Creates both DBs and tables on first Postgres start
```

---

## Adding a New Tenant

1. Add a new `DriverManagerDataSource` in `DataSourceConfig.java` pointing to the new database.
2. Register it in the `dataSources` map with a key (e.g. `"customer3"`).
3. Create the database in PostgreSQL (or add it to `01-init-tenants.sql`).
4. Requests with `X-Tenant-ID: customer3` will route automatically.
