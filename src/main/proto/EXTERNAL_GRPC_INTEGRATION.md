# 🔌 Integración con Servicio gRPC Externo (Risk Service)

Este microservicio **NO expone** un servidor gRPC.
Este microservicio **SÍ consume** un servicio gRPC externo de evaluación de riesgo.

---

## 📋 Prerequisitos

Necesitas tener acceso a un **Risk Service externo** que implemente el siguiente contrato:

### Contrato gRPC (risk_service.proto)

```protobuf
syntax = "proto3";

option java_multiple_files = true;
option java_package = "com.ec.netby.risk.grpc";

package risk;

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
  int32 score = 2;
  string correlation_id = 3;
}

message Debt {
  double amount = 1;
  double monthly_payment = 2;
  string creditor = 3;
}

message DebtListResponse {
  string cedula = 1;
  repeated Debt debts = 2;
  string correlation_id = 3;
}
```

---

## 🔧 Configuración

### 1. Desarrollo Local

El servicio externo debe estar corriendo en:
```
localhost:9000
```

**application.properties** (ya configurado):
```properties
quarkus.grpc.clients.risk-service.host=localhost
quarkus.grpc.clients.risk-service.port=9000
quarkus.grpc.clients.risk-service.use-plain-text=true
```

### 2. Docker / Kubernetes

Si el servicio externo está en un contenedor llamado `api-risk`:

```yaml
# docker-compose.yml (ejemplo)
services:
  api-credit:
    build: .
    environment:
      RISK_SERVICE_HOST: api-risk  # Nombre del contenedor
      RISK_SERVICE_PORT: 9000
    depends_on:
      - api-risk
    networks:
      - credit-network

  # Servicio externo (proporcionado por otro equipo)
  api-risk:
    image: netby/api-risk:1.0.0  # Imagen del servicio externo
    ports:
      - "9000:9000"
    networks:
      - credit-network
```

### 3. Producción (Variables de Entorno)

```bash
export RISK_SERVICE_HOST=risk-service.netby.svc.cluster.local
export RISK_SERVICE_PORT=9000
```

---

## ✅ Verificar Conectividad con el Servicio Externo

### Opción 1: grpcurl (recomendado)

```bash
# Instalar grpcurl
brew install grpcurl

# Listar servicios disponibles
grpcurl -plaintext localhost:9000 list

# Debería mostrar:
# risk.RiskService

# Invocar GetScore
grpcurl -plaintext -d '{"cedula":"0102030405","correlation_id":"test-001"}' \
  localhost:9000 risk.RiskService/GetScore

# Respuesta esperada:
{
  "cedula": "0102030405",
  "score": 75,
  "correlationId": "test-001"
}
```

### Opción 2: Telnet

```bash
telnet localhost 9000
# Si conecta, el servicio está disponible
```

### Opción 3: Desde el código (Health Check)

El cliente gRPC ya está configurado en:
```
src/main/java/com/ec/netby/credit/infrastructure/grpc/RiskServiceGrpcAdapter.java
```

---

## 🧪 Probar la Integración

### 1. Sin el servicio externo (Circuit Breaker + Fallback)

```bash
# Detener servicio externo (si lo tienes en Docker)
docker stop api-risk

# Hacer request
curl -X POST http://localhost:8080/api/v1/credit-evaluations \
  -H 'Content-Type: application/json' \
  -d '{
    "cedula": "0102030405",
    "monto": 5000.0,
    "salario": 2000.0
  }'

# Comportamiento esperado:
# - Retry 3 veces (500ms + jitter)
# - Timeout después de 5s
# - Circuit Breaker se abre después de 10 fallos
# - Fallback: score = 50 (conservador)
```

**Logs esperados:**
```
WARN  [RiskServiceGrpcAdapter] Circuit breaker activated - Using fallback for cedula: 0102030405
```

### 2. Con el servicio externo funcionando

```bash
# Iniciar servicio externo
docker start api-risk

# O si tienes el código:
cd ../api-risk
./mvnw quarkus:dev

# Hacer request
curl -X POST http://localhost:8080/api/v1/credit-evaluations \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-Id: test-integration-001' \
  -d '{
    "cedula": "0102030405",
    "monto": 5000.0,
    "salario": 2000.0
  }'
```

**Logs esperados:**
```
INFO  [RiskServiceGrpcAdapter] [test-integration-001] Calling Risk Service for cedula: 0102030405
INFO  [RiskServiceGrpcAdapter] [test-integration-001] Risk data received - Score: 85, Debts: 3
```

---

## 🔍 Monitoreo de la Integración

### Jaeger (Trazas Distribuidas)

1. Abrir http://localhost:16686
2. Servicio: `api-credit`
3. Buscar operación: `grpc.client.risk.evaluate`
4. Ver propagación del `correlation_id`

### Prometheus (Métricas)

```promql
# Latencia de llamadas gRPC
histogram_quantile(0.95,
  rate(grpc_client_processing_duration_seconds_bucket{service="risk-service"}[5m])
)

# Tasa de error
sum(rate(grpc_client_calls_total{service="risk-service",status!="OK"}[1m]))
/
sum(rate(grpc_client_calls_total{service="risk-service"}[1m]))

# Estado del Circuit Breaker
resilience4j_circuitbreaker_state{name="risk-service-circuit-breaker"}
```

---

## 🛡️ Resiliencia Configurada

| Patrón | Configuración | Ubicación |
|--------|--------------|-----------|
| **Retry** | 3 intentos, 500ms delay, 200ms jitter | `RiskServiceGrpcAdapter.java:44` |
| **Timeout** | 5 segundos | `RiskServiceGrpcAdapter.java:51` |
| **Circuit Breaker** | 10 requests, 50% ratio, 10s delay | `RiskServiceGrpcAdapter.java:52` |
| **Fallback** | Score = 50 (conservador) | `RiskServiceGrpcAdapter.java:107` |

---

## 🐛 Troubleshooting

### Error: `UNAVAILABLE: io exception`

**Causa**: Servicio externo no está disponible

**Solución**:
```bash
# Verificar que el servicio está corriendo
grpcurl -plaintext localhost:9000 list

# Verificar conectividad
telnet localhost 9000

# Revisar configuración
grep "risk-service" src/main/resources/application.properties
```

### Error: `DEADLINE_EXCEEDED`

**Causa**: El servicio responde lento (>5 segundos)

**Solución**: Ajustar timeout en `application.properties`:
```properties
quarkus.grpc.clients.risk-service.deadline=10s
```

### Error: Circuit Breaker OPEN constantemente

**Causa**: El servicio externo está fallando >50% de las veces

**Solución**:
1. Revisar logs del servicio externo
2. Verificar que el contrato gRPC es correcto
3. Ajustar parámetros del circuit breaker si es necesario

---

## 📊 Comportamiento del Cliente

### Flujo Normal (Servicio Externo OK)

```
1. Request POST /api/v1/credit-evaluations
   ↓
2. RiskServiceGrpcAdapter.evaluateRisk()
   ↓
3. Llamadas PARALELAS con Mutiny:
   ├─ GetScore(cedula, correlationId) [~2s]
   └─ GetDebts(cedula, correlationId) [~1.5s]
   ↓
4. Respuesta combinada: RiskData
   ↓
5. Regla de negocio → APPROVED/REJECTED
```

**Latencia total esperada**: ~2-3 segundos

### Flujo con Fallo (Servicio Externo caído)

```
1. Request POST /api/v1/credit-evaluations
   ↓
2. RiskServiceGrpcAdapter.evaluateRisk()
   ↓
3. Intento 1: UNAVAILABLE (500ms)
   ↓
4. Intento 2: UNAVAILABLE (500ms + jitter)
   ↓
5. Intento 3: UNAVAILABLE (500ms + jitter)
   ↓
6. Circuit Breaker OPEN (después de 10 fallos)
   ↓
7. Fallback: RiskData(score=50, debts=[], correlationId)
   ↓
8. Regla de negocio → REJECTED (score bajo)
```

**Latencia con retry**: ~5-6 segundos
**Latencia con circuit breaker abierto**: <100ms (inmediato)

---

## 🔗 Referencias

- **Contrato gRPC**: `src/main/proto/risk_service.proto`
- **Cliente gRPC**: `src/main/java/com/ec/netby/credit/infrastructure/grpc/RiskServiceGrpcAdapter.java`
- **Configuración**: `src/main/resources/application.properties:12-24`
- **Resiliencia**: MicroProfile Fault Tolerance + SmallRye

---

## ✅ Checklist de Integración

- [ ] Servicio externo corriendo en `localhost:9000` (dev)
- [ ] Probar conectividad con `grpcurl`
- [ ] Ejecutar request de prueba
- [ ] Verificar logs con `correlation_id`
- [ ] Revisar trazas en Jaeger
- [ ] Simular fallo y verificar circuit breaker
- [ ] Configurar variables de entorno para producción

---

**¿Necesitas el servicio externo de riesgo?**

Si no tienes acceso al servicio externo, puedes:
1. Usar el **fallback** (score=50) para pruebas iniciales
2. Solicitar acceso al equipo de Risk Service
3. Crear un mock simple del servicio para desarrollo local

