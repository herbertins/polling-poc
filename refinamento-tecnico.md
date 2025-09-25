# Refinamento Técnico - POC Sistema de Contratos com Atualização em Tempo Real

## 1. Visão Geral da Solução

### Problema
- Clientes com 1000+ contratos precisam visualizar valores atualizados
- SLA de 8 segundos para resposta da API
- Dados com pelo menos 1 dia de defasagem
- Não alterar sistema produto (serviço externo)

### Solução Técnica Proposta
**Arquitetura CQRS + WebSocket + Polling** com:
- Read Model otimizado (banco rápido)
- Atualização assíncrona em background
- Push em tempo real via WebSocket
- Fallback para Polling

## 2. Stack Técnica

### Backend (Java)
- **Framework**: Spring Boot 3.x
- **Banco Principal**: PostgreSQL (dados persistentes)
- **Cache/Read Model**: Redis
- **Message Queue**: RabbitMQ
- **WebSocket**: Spring WebSocket + STOMP
- **Containerização**: Docker + Docker Compose

### Frontend (JavaScript)
- **Framework**: Vanilla JavaScript + HTML5
- **WebSocket Client**: Native WebSocket API + SockJS (fallback)
- **UI Components**: Bootstrap 5 (responsivo)
- **Build**: Webpack (opcional para módulos)

### Infraestrutura
- **Container Orchestration**: Docker Compose
- **Reverse Proxy**: Nginx
- **Monitoring**: Actuator + Micrometer

## 3. Arquitetura de Componentes

```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   Frontend      │◄───┤   API Gateway    │◄───┤   Backend       │
│   (JavaScript)  │    │   (Nginx)        │    │   (Spring Boot) │
└─────────────────┘    └──────────────────┘    └─────────────────┘
         │                                               │
         │ WebSocket                                     │
         └───────────────────────────────────────────────┘
                                │
                                ▼
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│     Redis       │◄───┤  Background      │◄───┤   RabbitMQ      │
│  (Read Model)   │    │  Workers         │    │  (Job Queue)    │
└─────────────────┘    └──────────────────┘    └─────────────────┘
                                │
                                ▼
                       ┌─────────────────┐
                       │ Sistema Produto │
                       │ (Serviço Ext.)  │
                       └─────────────────┘
```

## 4. Fluxo de Funcionamento

### 4.1 Listagem Inicial (< 8s)
1. **Frontend** solicita página de contratos
2. **Backend** consulta Redis (Read Model)
3. Retorna dados cached + flag `stale=true` para dados desatualizados
4. **Frontend** renderiza lista imediatamente

### 4.2 Atualização Assíncrona
1. **Backend** envia jobs para RabbitMQ (contratos stale)
2. **Workers** processam em paralelo (10-50 concurrent)
3. Chama serviço produto com timeout/retry
4. Atualiza Redis + notifica via WebSocket
5. **Frontend** recebe updates em tempo real

### 4.3 Fallback Strategy
- WebSocket falha → Polling a cada 2s
- Timeout no produto → Circuit Breaker
- Redis falha → PostgreSQL direct

## 5. Estrutura de Diretórios da POC

```
poc/
├── docker-compose.yml
├── README.md
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/poc/contratos/
│       ├── ContratosApplication.java
│       ├── config/
│       │   ├── WebSocketConfig.java
│       │   ├── RedisConfig.java
│       │   └── RabbitConfig.java
│       ├── controller/
│       │   ├── ContratosController.java
│       │   └── WebSocketController.java
│       ├── service/
│       │   ├── ContratosService.java
│       │   ├── ProdutoService.java
│       │   └── BackgroundUpdateService.java
│       ├── model/
│       │   ├── Contrato.java
│       │   └── ContratoUpdate.java
│       └── worker/
│           └── ContractUpdateWorker.java
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── index.html
│   ├── js/
│   │   ├── app.js
│   │   ├── websocket-client.js
│   │   └── contracts-manager.js
│   ├── css/
│   │   └── styles.css
│   └── assets/
└── infrastructure/
    ├── nginx/
    │   └── nginx.conf
    └── monitoring/
        └── prometheus.yml
```

## 6. Componentes Principais

### 6.1 Backend Components

#### ContratosController.java
```java
@RestController
@RequestMapping("/api/contratos")
public class ContratosController {
    
    @GetMapping
    public ResponseEntity<PagedResponse<Contrato>> listarContratos(
        @RequestParam int page,
        @RequestParam int size,
        @RequestParam String clienteId
    ) {
        // Consulta Redis primeiro (< 100ms)
        // Dispara atualização async se necessário
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<String> forceRefresh(@RequestParam String contratoId) {
        // Força atualização específica
    }
}
```

#### WebSocketController.java
```java
@Controller
public class WebSocketController {
    
    @MessageMapping("/subscribe.{clienteId}")
    @SendToUser("/queue/updates")
    public void subscribe(@DestinationVariable String clienteId) {
        // Subscreve cliente para updates
    }
}
```

#### BackgroundUpdateService.java
```java
@Service
public class BackgroundUpdateService {
    
    @RabbitListener(queues = "contract.update.queue")
    public void processContractUpdate(ContractUpdateMessage message) {
        // Chama sistema produto
        // Aplica circuit breaker + retry
        // Atualiza Redis + notifica WebSocket
    }
}
```

### 6.2 Frontend Components

#### websocket-client.js
```javascript
class WebSocketClient {
    constructor(url) {
        this.url = url;
        this.connection = null;
        this.reconnectAttempts = 0;
        this.maxReconnectAttempts = 5;
    }
    
    connect() {
        // WebSocket connection with fallback to polling
    }
    
    onMessage(callback) {
        // Handle real-time updates
    }
}
```

#### contracts-manager.js
```javascript
class ContractsManager {
    constructor() {
        this.wsClient = new WebSocketClient('/ws/contratos');
        this.contracts = new Map();
        this.currentPage = 1;
    }
    
    async loadContracts(page = 1) {
        // Load from API with pagination
        // Show stale data immediately
        // Subscribe to updates
    }
    
    handleRealTimeUpdate(update) {
        // Update specific contract in UI
        // Show loading states
    }
}
```

## 7. Configuração Docker

### docker-compose.yml
```yaml
version: '3.8'
services:
  backend:
    build: ./backend
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
    depends_on:
      - redis
      - rabbitmq
      - postgres

  frontend:
    build: ./frontend
    ports:
      - "3000:80"
    depends_on:
      - backend

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data

  rabbitmq:
    image: rabbitmq:3-management
    ports:
      - "5672:5672"
      - "15672:15672"
    environment:
      - RABBITMQ_DEFAULT_USER=poc
      - RABBITMQ_DEFAULT_PASS=poc123

  postgres:
    image: postgres:15
    ports:
      - "5432:5432"
    environment:
      - POSTGRES_DB=contratos
      - POSTGRES_USER=poc
      - POSTGRES_PASSWORD=poc123
    volumes:
      - postgres_data:/var/lib/postgresql/data

  nginx:
    image: nginx:alpine
    ports:
      - "80:80"
    volumes:
      - ./infrastructure/nginx/nginx.conf:/etc/nginx/nginx.conf
    depends_on:
      - frontend
      - backend

volumes:
  redis_data:
  postgres_data:
```

## 8. Métricas e SLAs

### SLAs Definidos
- **Listagem Inicial**: < 8s (target: < 500ms)
- **Updates em Tempo Real**: < 2s por contrato
- **Disponibilidade**: 99.9%
- **Throughput**: 1000 contratos/req suportados

### Métricas Monitoradas
- Latência P50/P90/P99 da API
- Taxa de hit do cache Redis
- Tempo médio de atualização por contrato
- Taxa de sucesso do WebSocket vs Polling
- Throughput do sistema produto

## 9. Estratégias de Resiliência

### Circuit Breaker
```java
@CircuitBreaker(name = "produto-service", fallbackMethod = "fallbackGetContrato")
@TimeLimiter(name = "produto-service")
@Retry(name = "produto-service")
public CompletableFuture<ContratoValor> getContratoAtualizado(String contratoId) {
    // Chamada para sistema produto
}
```

### Rate Limiting
- 200 RPS por tenant
- Token bucket algorithm
- Throttling adaptativo

### Caching Strategy
- **L1**: Application cache (30s TTL)
- **L2**: Redis (15min TTL)
- **L3**: PostgreSQL (persistent)

## 10. Plano de Implementação

### Sprint 1 (2 semanas)
- [ ] Setup infraestrutura Docker
- [ ] API básica de listagem com Redis
- [ ] Frontend simples com paginação
- [ ] Integração básica sistema produto

### Sprint 2 (2 semanas)
- [ ] WebSocket implementation
- [ ] Background workers com RabbitMQ
- [ ] Circuit breaker + retry logic
- [ ] Polling fallback

### Sprint 3 (1 semana)
- [ ] Métricas e monitoring
- [ ] Performance tuning
- [ ] Documentação e testes

## 11. Comandos de Execução

```bash
# Subir ambiente completo
docker-compose up -d

# Logs do backend
docker-compose logs -f backend

# Acessar aplicação
# Frontend: http://localhost:3000
# Backend API: http://localhost:8080/api
# RabbitMQ Management: http://localhost:15672

# Parar ambiente
docker-compose down
```

## 12. Testes da POC

### Cenários de Teste
1. **Load Test**: 1000 contratos simultâneos
2. **WebSocket**: Atualizações em tempo real
3. **Fallback**: Desconectar WebSocket → Polling
4. **Circuit Breaker**: Simular falha sistema produto
5. **Performance**: Medir SLA < 8s

### Ferramentas
- JMeter (load testing)
- WebSocket King (WS testing)
- Actuator endpoints (metrics)

---

**Esta POC demonstra a viabilidade técnica da solução proposta, validando as 3 tecnologias (WebSocket, Polling, e background processing) em um ambiente controlado e containerizado.**