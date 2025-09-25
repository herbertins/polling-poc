# Arquitetura de Solução - POC Contratos
## Versão Atualizada - Setembro 2025

```
┌─────────────────── CAMADA DE APRESENTAÇÃO ───────────────────┐
│                                                               │
│  Frontend (React/Vue SPA)                                     │
│  ├── Nginx Reverse Proxy (porta 80)                          │
│  ├── WebSocket Client (notificações em tempo real)           │
│  └── CDN/CloudFront (produção)                              │
│                                                               │
└───────────────────────┬───────────────────────────────────────┘
                        │ HTTP/HTTPS + WebSocket
                        ▼
┌─────────────────── GATEWAY & LOAD BALANCER ───────────────────┐
│                                                               │
│  API Gateway / Application Load Balancer                     │
│  ├── Rate Limiting & Throttling                              │
│  ├── Authentication & Authorization                          │
│  ├── Request/Response Logging                                │
│  └── CORS & Security Headers                                 │
│                                                               │
└───────────────────────┬───────────────────────────────────────┘
                        │ Routing
                        ▼
┌─────────────────── CAMADA DE APLICAÇÃO ───────────────────────┐
│                                                               │
│  Spring Boot API (Java 21)                                   │
│  ├── Controllers (/api/v1/contratos)                         │
│  ├── Services (Business Logic)                               │
│  ├── DTOs & Validation (Jakarta Bean Validation)            │
│  ├── WebSocket Handler (notificações)                        │
│  └── Actuator (health checks, metrics)                       │
│                                                               │
└─────────┬─────────────────────┬─────────────────────┬─────────┘
          │                     │                     │
          ▼                     ▼                     ▼
┌─── CACHE LAYER ───┐  ┌─── MESSAGE BROKER ───┐  ┌─── DADOS ────┐
│                   │  │                      │  │              │
│  Redis Cluster    │  │  RabbitMQ           │  │  PostgreSQL  │
│  ├── Session      │  │  ├── Queues         │  │  ├── Schema  │
│  ├── Rate Limit   │  │  ├── Exchanges      │  │  ├── Índices │
│  ├── Read Model   │  │  ├── Dead Letter    │  │  ├── Triggers│
│  └── Hot Data     │  │  └── Monitoring     │  │  └── Backups │
│                   │  │                     │  │              │
└───────────────────┘  └─────────────────────┘  └──────────────┘

┌─────────────────── PROCESSAMENTO ASSÍNCRONO ─────────────────┐
│                                                               │
│  Background Jobs & Event Processing                          │
│  ├── Scheduled Tasks (Spring @Scheduled)                     │
│  ├── Message Consumers (RabbitMQ Listeners)                  │
│  ├── Event Sourcing (opcional)                              │
│  └── Bulk Operations (batch processing)                      │
│                                                               │
└───────────────────────────────────────────────────────────────┘

┌─────────────────── INTEGRAÇÃO EXTERNA ───────────────────────┐
│                                                               │
│  Sistemas Externos                                            │
│  ├── Sistema Produto (REST API)                             │
│  │   ├── Circuit Breaker (Resilience4j)                     │
│  │   ├── Retry Policy (exponential backoff)                 │
│  │   └── Timeout Configuration                               │
│  ├── Serviços de Pagamento                                   │
│  └── APIs de Terceiros                                       │
│                                                               │
└───────────────────────────────────────────────────────────────┘

┌─────────────────── OBSERVABILIDADE ──────────────────────────┐
│                                                               │
│  Monitoring & Logging                                         │
│  ├── Metrics (Micrometer + Prometheus)                       │
│  ├── Distributed Tracing (Zipkin/Jaeger)                     │
│  ├── Centralized Logging (ELK Stack)                         │
│  ├── Health Checks & Alerts                                  │
│  └── Performance Monitoring (APM)                            │
│                                                               │
└───────────────────────────────────────────────────────────────┘
```

## Fluxo de Dados Principal

### 1. Consulta de Contratos
```
Cliente → Nginx → Spring Boot API → Cache (Redis) ┐
   ↑                                              │
   └─ Response ← JSON ← Service Logic ← DB (PostgreSQL)
```

### 2. Atualização de Contratos (Event-Driven)
```
API Request → Controller → Service → Database
     ↓
Message Queue (RabbitMQ) → Background Worker → External System
     ↓
Cache Update → WebSocket → Frontend Notification
```

### 3. Resiliência e Performance
```
┌── Circuit Breaker ──┐
│  ┌── Retry Policy ──┤
│  │  ┌── Timeout ────┤
│  │  │  ┌── Cache ───┤ → External Service
│  │  │  └── Fallback ┘
│  │  └─────────────────┘
│  └───────────────────────┘
└─────────────────────────────┘
```

## Tecnologias Utilizadas

### Backend
- **Runtime**: Java 21 (Eclipse Temurin)
- **Framework**: Spring Boot 3.1.5
- **Build**: Maven 3.9.11
- **Validation**: Jakarta Bean Validation
- **Resilience**: Resilience4j

### Infraestrutura
- **Container**: Docker + Docker Compose
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Message Broker**: RabbitMQ 3
- **Reverse Proxy**: Nginx

### Observabilidade
- **Metrics**: Spring Boot Actuator
- **Health Checks**: Built-in endpoints
- **Logging**: SLF4J + Logback

## Considerações de Produção

### Escalabilidade
- **Horizontal**: Multiple container instances
- **Load Balancer**: Application Load Balancer (AWS)
- **Database**: Read replicas + Connection pooling
- **Cache**: Redis Cluster

### Segurança
- **Authentication**: JWT tokens
- **Authorization**: Role-based access control
- **API Security**: Rate limiting, input validation
- **Infrastructure**: VPC, Security Groups, WAF

### Deployment
- **Containerization**: Docker images
- **Orchestration**: Kubernetes ou ECS
- **CI/CD**: GitHub Actions + Azure DevOps
- **Infrastructure as Code**: Terraform ou ARM templates