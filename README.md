# PolicyForge

A cloud-native, internet-scale authorization service providing real-time policy evaluation using Attribute-Based Access Control (ABAC).

## Overview

PolicyForge is a standalone authorization service that answers one question: **"Can this user perform this action on this resource?"** Instead of hardcoded authorization logic scattered across microservices, teams define policies declaratively and PolicyForge evaluates them at runtime via gRPC and REST APIs.

## Features

- **Attribute-Based Access Control (ABAC)** — Composable policy evaluation with AND/OR/NOT logic
- **Policy Versioning** — Every policy change creates a new version with full audit trail
- **OAuth 2.0 / OIDC Integration** — JWT validation and token introspection (RFC 7662)
- **High Performance** — <5ms p99 for cached decisions with Caffeine local cache
- **Resilient** — Circuit breaker pattern with graceful degradation (Resilience4j)
- **Observability** — Prometheus metrics, structured JSON logging, Grafana dashboards
- **Kubernetes Native** — Health probes, Helm charts, Docker Compose for local dev
- **SDK** — Java client SDK with Spring Security integration and Envoy ext_authz support

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      PolicyForge                             │
├─────────────┬──────────────┬──────────────┬─────────────────┤
│   PDP       │     PAP      │   Token      │   Audit &       │
│  (Module 1) │  (Module 2)  │ Introspection│ Observability   │
│             │              │  (Module 3)  │   (Module 4)    │
├─────────────┴──────────────┴──────────────┴─────────────────┤
│                    SDK & Enforcement (Module 5)              │
├─────────────────────────────────────────────────────────────┤
│         PostgreSQL          │        Redis Cache            │
└─────────────────────────────────────────────────────────────┘
```

## Quick Start

### Prerequisites

- Java 17+
- Docker & Docker Compose
- Maven 3.8+

### Running Locally

```bash
# Start infrastructure (PostgreSQL, Redis)
docker-compose up -d postgres redis

# Build and run the service
./mvnw clean package -DskipTests
java -jar target/policyforge-1.0.0.jar

# Or run everything with Docker Compose
docker-compose up -d
```

### API Endpoints

- **REST API**: `http://localhost:8080`
- **gRPC**: `localhost:9090`
- **Prometheus Metrics**: `http://localhost:8080/actuator/prometheus`
- **Health**: `http://localhost:8080/actuator/health`

## Modules

| Module | Description |
|--------|-------------|
| **PDP** | Policy Decision Point — core ABAC evaluation engine |
| **PAP** | Policy Administration Point — CRUD API for policies |
| **Token Introspection** | OAuth 2.0 / OIDC token validation and claim extraction |
| **Audit & Observability** | Metrics, logging, health probes, Grafana dashboards |
| **SDK** | Java client SDK, Spring Security integration, Envoy filter |

## Tech Stack

- **Runtime**: Java 17, Spring Boot 3.2
- **RPC**: gRPC (grpc-java)
- **Storage**: PostgreSQL (policy store), Redis (distributed cache)
- **Caching**: Caffeine (local cache)
- **Resilience**: Resilience4j (circuit breaker)
- **Metrics**: Prometheus + Micrometer
- **Deployment**: Docker Compose, Kubernetes + Helm
- **Testing**: JUnit 5, Testcontainers

## License

Apache 2.0
