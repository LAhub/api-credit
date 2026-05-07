# Credit API - Microservicio de Evaluación de Crédito

Microservicio reactivo enterprise que **consume un servicio gRPC externo** de evaluación de riesgo.

## 🏗️ Arquitectura

- **Patrón**: Hexagonal (Ports & Adapters)
- **Domain-Driven Design**: Capa de dominio pura sin dependencias de frameworks
- **Reactividad**: Mutiny (100% non-blocking)
- **API**: REST
- **Integración**: Cliente gRPC (consume servicio externo de riesgo)
- **Persistencia**: Panache + Hibernate Reactive + PostgreSQL
- **Observabilidad**: OpenTelemetry + Jaeger + Prometheus
- **Resiliencia**: Retry, Timeout, CircuitBreaker, Fallback
- **Errores**: RFC 7807 Problem Details

---

## ⚠️ IMPORTANTE: Servicio gRPC Externo

Este microservicio **requiere** un servicio gRPC externo de evaluación de riesgo corriendo en:
- **Desarrollo**: `localhost:9000`
- **Producción**: Configurar `RISK_SERVICE_HOST` y `RISK_SERVICE_PORT`

**Ver detalles**: [EXTERNAL_GRPC_INTEGRATION.md](src/main/proto/EXTERNAL_GRPC_INTEGRATION.md)

---

## 🚀 Inicio Rápido

### Prerrequisitos

- Java 21
- Docker & Docker Compose
- Maven 3.9+
- **Servicio gRPC externo** corriendo en `localhost:9000`

### Iniciar el Microservicio

```bash
./start.sh
```

Endpoints disponibles:
- **API REST**: http://localhost:8080/api
- **Swagger UI**: http://localhost:8080/swagger-ui
- **Health**: http://localhost:8080/health
- **Jaeger UI**: http://localhost:16686
- **Prometheus**: http://localhost:9090

**Ver guía completa**: [QUICKSTART.md](./QUICKSTART.md)

---

## 🔌 Integración con Servicio Externo

### Verificar Conectividad

```bash
# Con grpcurl
grpcurl -plaintext localhost:9000 list

# Debería mostrar:
# risk.RiskService
```

### Configuración

```properties
# application.properties (desarrollo local)
quarkus.grpc.clients.risk-service.host=localhost
quarkus.grpc.clients.risk-service.port=9000

# Producción (variables de entorno)
RISK_SERVICE_HOST=api-risk
RISK_SERVICE_PORT=9000
```

---

## 🧪 Probar el API

```bash
curl -X POST http://localhost:8080/api/v1/credit-evaluations \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-Id: test-123' \
  -d '{
    "cedula": "0102030405",
    "monto": 5000.0,
    "salario": 2000.0
  }'
```

**Respuesta esperada (201 Created):**
```json
{
  "cedula": "0102030405",
  "monto": 5000.0,
  "salario": 2000.0,
  "score": 85,
  "deudaMensualTotal": 450.50,
  "estado": "APPROVED",
  "fecha": "2026-05-07T10:30:00"
}
```

---

## 🔄 Flujo Reactivo

1. **REST API** recibe request y extrae/genera `X-Correlation-Id`
2. **Domain Service** valida cédula ecuatoriana (módulo 10)
3. **gRPC Client** llama al **servicio externo** en paralelo:
   - `GetScore(cedula, correlationId)` → score 0-100
   - `GetDebts(cedula, correlationId)` → lista de deudas
4. **Mutiny** combina respuestas en paralelo (~2s total)
5. **Regla de Negocio**:
   - ✅ APROBADO: `score > 70` AND `(deuda + monto) < (salario * 0.40)`
   - ❌ RECHAZADO: en caso contrario
6. **Panache** persiste resultado de forma reactiva
7. **OpenTelemetry** propaga `correlationId` end-to-end

---

## 🛡️ Resiliencia (Fault Tolerance)

### Configuración del Cliente gRPC

| Patrón | Configuración |
|--------|---------------|
| **Retry** | 3 intentos, 500ms delay, 200ms jitter |
| **Timeout** | 5 segundos |
| **Circuit Breaker** | Umbral 10 req, 50% failure ratio, 10s delay |
| **Fallback** | Score conservador (50) cuando falla |

### Comportamiento ante Fallos

**Servicio externo caído**:
1. Retry automático (3 intentos)
2. Circuit Breaker se abre después de 10 fallos
3. Fallback: score = 50 (rechaza crédito por defecto)

**Logs esperados**:
```
WARN  Circuit breaker activated - Using fallback for cedula: 0102030405
```

---

## 📈 Observabilidad

### Trazas Distribuidas (Jaeger)

1. Abrir http://localhost:16686
2. Seleccionar servicio: `api-credit`
3. Buscar por `correlation.id`
4. Ver flujo completo:
   - `rest.creditEvaluation` (API REST)
   - `grpc.client.risk.evaluate` (llamada externa)

### Métricas (Prometheus)

```promql
# Latencia P95 del endpoint REST
histogram_quantile(0.95,
  rate(http_server_requests_seconds_bucket{uri="/api/v1/credit-evaluations"}[5m])
)

# Tasa de error del cliente gRPC
sum(rate(grpc_client_calls_total{service="risk-service",status!="OK"}[1m]))
/
sum(rate(grpc_client_calls_total{service="risk-service"}[1m]))

# Estado del Circuit Breaker
resilience4j_circuitbreaker_state{name="risk-service-circuit-breaker"}
```

### Correlation ID End-to-End

```
REST Request → Domain Service → gRPC Client → Servicio Externo
[test-123]       [test-123]      [test-123]     [test-123]
```

---

## 🏛️ Estructura del Proyecto

```
src/main/java/com/ec/netby/credit/
├── domain/                         # ⬡ Dominio puro (sin frameworks)
│   ├── model/                      # Entidades y Value Objects
│   │   ├── CreditEvaluation.java
│   │   ├── RiskData.java
│   │   └── Debt.java
│   ├── port/                       # Interfaces (hexagonal)
│   │   ├── RiskServicePort.java           # ← Puerto para servicio externo
│   │   └── CreditEvaluationRepositoryPort.java
│   ├── service/                    # Lógica de negocio
│   │   ├── CreditEvaluationService.java
│   │   └── CedulaValidator.java
│   └── exception/                  # Excepciones de dominio
├── application/                    # ⬡ Capa de aplicación
│   ├── dto/                        # DTOs REST
│   └── mapper/                     # MapStruct mappers
└── infrastructure/                 # ⬡ Infraestructura
    ├── adapter/                    # Implementación de ports
    │   └── CreditEvaluationRepositoryAdapter.java
    ├── grpc/                       # ← Cliente gRPC (servicio externo)
    │   └── RiskServiceGrpcAdapter.java
    ├── persistence/                # Panache entities
    ├── rest/                       # REST endpoints
    │   ├── CreditEvaluationResource.java
    │   └── exception/              # RFC 7807 handlers
    └── config/                     # CDI configuration
```

---

## 📦 Contrato gRPC del Servicio Externo

**Ubicación**: `src/main/proto/risk_service.proto`

```protobuf
service RiskService {
  rpc GetScore(RiskRequest) returns (ScoreResponse) {}
  rpc GetDebts(RiskRequest) returns (DebtListResponse) {}
}

message RiskRequest {
  string cedula = 1;
  string correlation_id = 2;
}

message ScoreResponse {
  string cedula = 1;
  int32 score = 2;              // 0-100
  string correlation_id = 3;
}

message DebtListResponse {
  string cedula = 1;
  repeated Debt debts = 2;      // Mínimo 2 deudas
  string correlation_id = 3;
}
```

---

## 🧪 Ejecutar Tests

```bash
./mvnw test
```

Tests incluidos:
- ✅ Validación de cédula ecuatoriana
- ✅ Integración REST API
- ✅ Manejo de errores RFC 7807

---

## 🐳 Docker Compose

```yaml
services:
  postgres:       # Base de datos reactiva
  jaeger:         # Trazas distribuidas
  prometheus:     # Métricas

  # Servicio externo (proporcionado por otro equipo)
  api-risk:
    image: netby/api-risk:1.0.0
    ports:
      - "9000:9000"
```

---

## 🔧 Variables de Entorno (Producción)

```bash
# Base de datos
DB_HOST=postgres
DB_PORT=5432
DB_NAME=credit_db
DB_USER=postgres
DB_PASSWORD=secure_password

# Servicio gRPC externo
RISK_SERVICE_HOST=api-risk.netby.svc.cluster.local
RISK_SERVICE_PORT=9000

# Observabilidad
OTEL_ENDPOINT=http://jaeger:4317
```

---

## 📝 Documentación Adicional

- **Inicio Rápido**: [QUICKSTART.md](./QUICKSTART.md)
- **Integración gRPC**: [EXTERNAL_GRPC_INTEGRATION.md](src/main/proto/EXTERNAL_GRPC_INTEGRATION.md)

---

## 🎯 Features Implementadas

- ✅ Arquitectura Hexagonal
- ✅ Domain-Driven Design
- ✅ Reactividad 100% con Mutiny
- ✅ **Cliente gRPC (consume servicio externo)**
- ✅ Llamadas gRPC paralelas
- ✅ Panache Reactive + PostgreSQL
- ✅ Validación cédula ecuatoriana (módulo 10)
- ✅ Resiliencia: Retry, Timeout, CircuitBreaker, Fallback
- ✅ Observabilidad: OpenTelemetry, Jaeger, Prometheus
- ✅ Manejo de errores RFC 7807
- ✅ Correlation ID end-to-end
- ✅ OpenAPI/Swagger
- ✅ Health Checks
- ✅ Tests unitarios

---

## 🐛 Troubleshooting

### Error: Cannot connect to gRPC service

```bash
# Verificar que el servicio externo está corriendo
grpcurl -plaintext localhost:9000 list

# Verificar configuración
grep "risk-service" src/main/resources/application.properties
```

### Circuit Breaker activado constantemente

**Causa**: Servicio externo no disponible o fallando

**Solución**:
1. Verificar que el servicio externo está corriendo
2. Revisar logs del servicio externo
3. El sistema usa fallback (score=50) automáticamente

---

## 🛑 Detener Todo

```bash
./stop.sh
```

---

**Este microservicio es SOLO un cliente gRPC. NO expone servidor gRPC.**
