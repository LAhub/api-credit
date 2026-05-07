# 🚀 Guía de Inicio Rápido - API Credit

## 📋 Prerrequisitos

- ☕ **Java 21** (verificar: `java -version`)
- 🐳 **Docker & Docker Compose** (verificar: `docker --version`)
- 📦 **Maven 3.9+** (verificar: `./mvnw --version`)

---

## 🎯 Opción 1: Inicio Automático (Recomendado)

```bash
# 1. Dar permisos de ejecución
chmod +x start.sh stop.sh

# 2. Iniciar TODO
./start.sh
```

El script automáticamente:
1. ✅ Inicia PostgreSQL (puerto 5432)
2. ✅ Inicia Jaeger (UI en 16686, OTLP en 4317)
3. ✅ Inicia Prometheus (puerto 9090)
4. ✅ Compila la aplicación
5. ✅ Ejecuta Quarkus en modo dev (puerto 8080)

**Esperar a ver:** `Listening on: http://0.0.0.0:8080`

---

## 🛠️ Opción 2: Inicio Manual (Paso a Paso)

### Paso 1: Levantar Infraestructura

```bash
docker-compose up -d
```

Verificar que los contenedores están corriendo:
```bash
docker ps

# Deberías ver:
# - credit-postgres (5432:5432)
# - credit-jaeger (16686:16686, 4317:4317)
# - credit-prometheus (9090:9090)
```

### Paso 2: Esperar PostgreSQL

```bash
# Esperar ~10 segundos o verificar:
docker logs credit-postgres | grep "ready to accept connections"
```

### Paso 3: Compilar Aplicación

```bash
./mvnw clean package -DskipTests
```

### Paso 4: Iniciar Quarkus

```bash
./mvnw quarkus:dev
```

**Listo cuando veas:**
```
__  ____  __  _____   ___  __ ____  ______
 --/ __ \/ / / / _ | / _ \/ //_/ / / / __/
 -/ /_/ / /_/ / __ |/ , _/ ,< / /_/ /\ \
--\___\_\____/_/ |_/_/|_/_/|_|\____/___/

INFO  [io.quarkus] api-credit 1.0.0-SNAPSHOT on JVM started in 3.456s
```

---

## ✅ Verificar que Todo Está Funcionando

### 1. Health Check
```bash
curl http://localhost:8080/health

# ✅ Respuesta esperada:
{
  "status": "UP",
  "checks": [...]
}
```

### 2. Swagger UI
Abrir en navegador:
```
http://localhost:8080/swagger-ui
```

### 3. Jaeger UI
Abrir en navegador:
```
http://localhost:16686
```

### 4. Prometheus
Abrir en navegador:
```
http://localhost:9090
```

### 5. Métricas
```bash
curl http://localhost:8080/api/metrics
```

---

## 🧪 Probar el API

### Test 1: Evaluación APROBADA

```bash
curl -X POST http://localhost:8080/api/v1/credit-evaluations \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-Id: test-approved-001' \
  -d '{
    "cedula": "0102030405",
    "monto": 5000.0,
    "salario": 3000.0
  }'
```

**Respuesta esperada (201 Created):**
```json
{
  "cedula": "0102030405",
  "monto": 5000.0,
  "salario": 3000.0,
  "score": 85,
  "deudaMensualTotal": 320.50,
  "estado": "APPROVED",
  "fecha": "2026-05-07T10:30:00"
}
```

### Test 2: Evaluación RECHAZADA (Score bajo)

```bash
curl -X POST http://localhost:8080/api/v1/credit-evaluations \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-Id: test-rejected-002' \
  -d '{
    "cedula": "0102030405",
    "monto": 15000.0,
    "salario": 1500.0
  }'
```

### Test 3: Cédula Inválida (400 Bad Request)

```bash
curl -X POST http://localhost:8080/api/v1/credit-evaluations \
  -H 'Content-Type: application/json' \
  -d '{
    "cedula": "1234567890",
    "monto": 5000.0,
    "salario": 2000.0
  }'
```

**Respuesta esperada (400):**
```json
{
  "type": "https://api.netby.com/problems/invalid-cedula",
  "title": "Invalid Cedula",
  "status": 400,
  "detail": "Invalid cedula: 1234567890",
  "correlation_id": "...",
  "timestamp": "..."
}
```

---

## 📊 Monitoreo y Observabilidad

### Ver Trazas en Jaeger

1. Abrir http://localhost:16686
2. Seleccionar servicio: **api-credit**
3. Click en **Find Traces**
4. Ver el flujo completo:
   - `rest.creditEvaluation` (REST API)
   - `grpc.client.risk.evaluate` (llamada gRPC)
   - `risk.getScore` (servidor gRPC)
   - `risk.getDebts` (servidor gRPC)

### Métricas en Prometheus

1. Abrir http://localhost:9090
2. Queries útiles:

**Latencia P95 del endpoint:**
```promql
histogram_quantile(0.95,
  rate(http_server_requests_seconds_bucket{uri="/api/v1/credit-evaluations"}[5m])
)
```

**Tasa de error:**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[1m]))
/
sum(rate(http_server_requests_seconds_count[1m]))
```

**Circuit Breaker:**
```promql
resilience4j_circuitbreaker_state{name="risk-service-circuit-breaker"}
```

---

## 🔄 Flujo Completo del Request

```
1. POST /api/v1/credit-evaluations
   ↓
2. Validación (cédula ecuatoriana módulo 10)
   ↓
3. Llamada gRPC PARALELA a Risk Service:
   ├─ getScore() [2s latencia] ─┐
   └─ getDebts() [1.5s latencia]─┤
                                  ↓
4. Regla de Negocio:
   - score > 70 ✓
   - (deuda + monto) < salario * 0.40 ✓
   ↓
5. Persistencia Reactiva (Panache + PostgreSQL)
   ↓
6. Response 201 Created
```

**Tiempo total esperado:** ~2-3 segundos

---

## 🛡️ Resiliencia en Acción

### Test Circuit Breaker

1. Detener el servidor gRPC (simulación):
```bash
# En otra terminal
docker-compose stop
```

2. Hacer 10+ requests:
```bash
for i in {1..15}; do
  curl -X POST http://localhost:8080/api/v1/credit-evaluations \
    -H 'Content-Type: application/json' \
    -d '{"cedula":"0102030405","monto":5000,"salario":2000}' &
done
```

3. Observar:
   - ✅ Primeros requests: Retry (3 intentos)
   - ✅ Después de 10 fallos: Circuit Breaker OPEN
   - ✅ Fallback: Score = 50 (conservador)

4. Logs esperados:
```
WARN  Circuit breaker activated - Using fallback for cedula: 0102030405
```

---

## 🐛 Troubleshooting

### Error: Port 8080 already in use
```bash
# Matar proceso en puerto 8080
lsof -ti:8080 | xargs kill -9
```

### Error: PostgreSQL connection refused
```bash
# Verificar que PostgreSQL está corriendo
docker logs credit-postgres

# Si no está, iniciarlo:
docker-compose up -d postgres
```

### Error: Cannot connect to gRPC service
```bash
# Verificar que el servidor gRPC está levantado
# (En este proyecto, el MISMO microservicio expone gRPC en 9000)

# Verificar puerto:
lsof -i :9000

# Debería mostrar:
# COMMAND   PID   USER   FD   TYPE  DEVICE SIZE/OFF NODE NAME
# java    12345  user   123u  IPv4  ...      0t0  TCP *:9000 (LISTEN)
```

### Logs no aparecen en Jaeger
```bash
# Verificar Jaeger:
docker logs credit-jaeger

# Verificar configuración:
curl http://localhost:8080/q/health/ready | jq '.checks[] | select(.name=="opentelemetry")'
```

---

## 🛑 Detener Todo

```bash
./stop.sh
```

O manualmente:
```bash
# 1. Ctrl+C en la terminal de Quarkus

# 2. Detener contenedores
docker-compose down

# 3. (Opcional) Borrar volúmenes de PostgreSQL
docker-compose down -v
```

---

## 📂 Endpoints Disponibles

| Endpoint | Método | Descripción |
|----------|--------|-------------|
| `/api/v1/credit-evaluations` | POST | Evaluar crédito |
| `/health` | GET | Health check |
| `/health/live` | GET | Liveness probe |
| `/health/ready` | GET | Readiness probe |
| `/api/metrics` | GET | Métricas Prometheus |
| `/swagger-ui` | GET | Documentación interactiva |
| `/openapi` | GET | Spec OpenAPI |
| `/q/dev` | GET | Dev UI (solo dev mode) |

---

## 🎓 Próximos Pasos

1. ✅ Revisar trazas distribuidas en Jaeger
2. ✅ Explorar métricas en Prometheus
3. ✅ Probar diferentes escenarios (aprobado/rechazado)
4. ✅ Simular fallos y ver resiliencia
5. ✅ Revisar el código fuente (arquitectura hexagonal)
6. ✅ Ejecutar tests: `./mvnw test`

---

## 📞 Soporte

- **Logs**: Revisar consola de Quarkus
- **Docker logs**: `docker-compose logs -f`
- **Health**: http://localhost:8080/health
- **Dev UI**: http://localhost:8080/q/dev (modo dev)

---

**¡Listo para evaluar créditos! 🎉**
