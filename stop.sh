#!/bin/bash

echo "🛑 Stopping Credit API Microservice..."
echo ""

# Stop Docker Compose
echo "📦 Stopping infrastructure..."
docker-compose down

echo ""
echo "✅ All services stopped!"
