#!/bin/bash

echo "🚀 Starting Credit API Microservice..."
echo ""

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Step 1: Start Docker Compose
echo -e "${YELLOW}📦 Step 1: Starting infrastructure (PostgreSQL, Jaeger, Prometheus)...${NC}"
docker-compose up -d

# Wait for PostgreSQL to be ready
echo -e "${YELLOW}⏳ Waiting for PostgreSQL to be ready...${NC}"
sleep 5

# Step 2: Build the application
echo -e "${YELLOW}🔨 Step 2: Building application...${NC}"
./mvnw clean package -DskipTests

# Step 3: Start Quarkus in dev mode
echo -e "${YELLOW}🚀 Step 3: Starting Quarkus application...${NC}"
echo ""
echo -e "${GREEN}✅ Infrastructure started!${NC}"
echo ""
echo "📊 Available endpoints:"
echo "  - API:         http://localhost:8080/api"
echo "  - Swagger UI:  http://localhost:8080/swagger-ui"
echo "  - Health:      http://localhost:8080/health"
echo "  - Metrics:     http://localhost:8080/api/metrics"
echo "  - Jaeger UI:   http://localhost:16686"
echo "  - Prometheus:  http://localhost:9090"
echo ""
echo "🧪 Test endpoint:"
echo "  curl -X POST http://localhost:8080/api/v1/credit-evaluations \\"
echo "    -H 'Content-Type: application/json' \\"
echo "    -H 'X-Correlation-Id: test-123' \\"
echo "    -d '{\"cedula\":\"0102030405\",\"monto\":5000,\"salario\":2000}'"
echo ""
echo -e "${YELLOW}Starting Quarkus dev mode...${NC}"
echo ""

./mvnw quarkus:dev
