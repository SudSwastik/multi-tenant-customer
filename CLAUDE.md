# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Build
./mvnw clean package -DskipTests

# Run tests
./mvnw test

# Run a single test class
./mvnw test -Dtest=MultiTenantCustomerApplicationTests

# Run the app locally (requires Postgres running on localhost:5432)
./mvnw spring-boot:run

# Start Postgres via Docker Compose (app requires databases to exist first)
docker-compose up postgres

# Build and run everything with Docker Compose
./mvnw clean package -DskipTests && docker-compose up --build

# Smoke-test tenants against a running app
bash test.sh
```

## Architecture

This is a Spring Boot 4 / Java 25 multi-tenant REST API that routes each HTTP request to a tenant-specific PostgreSQL database using the `X-Tenant-ID` request header.

**Tenant routing flow (per request):**
1. `TenantFilter` (`config/`) — `OncePerRequestFilter` that reads `X-Tenant-ID` header and writes it into `TenantContext`. Defaults to `customer1` if the header is absent.
2. `TenantInterceptor` (`tenant/`) — `HandlerInterceptor` that also reads `X-Tenant-ID` but rejects requests missing the header with HTTP 400. Both `TenantFilter` and `TenantInterceptor` set `TenantContext`; the interceptor is stricter.
3. `TenantContext` — `ThreadLocal<String>` holder. **Must be cleared after every request** to avoid cross-tenant leaks when Tomcat reuses threads.
4. `MultiTenantDataSource` — extends `AbstractRoutingDataSource`, calls `TenantContext.getTenant()` to pick the target `DataSource` key at connection time.
5. `TenantIdentifierResolver` / `TenantConnectionProvider` (`tenant/`) — Hibernate SPI implementations that expose the same routing logic to the JPA layer.

**Data sources** are hardcoded in `DataSourceConfig`: `customer1` → `customer1_db`, `customer2` → `customer2_db`, both on `localhost:5432`. The default datasource is `customer1`.

**Database init:** `infra/01-init-tenants.sql` (referenced but missing from tree) should create both databases. Run it manually against your Postgres instance before starting the app. Hibernate `ddl-auto: update` creates/migrates the `customers` table automatically.

**Customer domain** (`customer/`) follows a standard controller → service → repository layering over a single `Customer` entity (`id`, `name`, `email`).

## Key design constraints

- Adding a new tenant requires changes in `DataSourceConfig` (new `DataSource` entry) and that the corresponding database exists in Postgres.
- `TenantContext.clear()` in `TenantInterceptor.afterCompletion` is the authoritative cleanup point — do not remove it.
- The `TenantFilter` default-to-`customer1` and the `TenantInterceptor` hard-reject-on-missing-header are contradictory; both are active. The interceptor runs after the filter and will reject requests the filter would have defaulted. Resolve this before adding new endpoints.
