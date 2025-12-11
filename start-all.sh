#!/bin/bash

echo "🚀 Starting ToggleCover Microservices Platform..."
echo "================================================"

# Stop any running containers
echo "📦 Stopping existing containers..."
docker-compose down 2>/dev/null

# Clean up Docker resources
echo "🧹 Cleaning up Docker resources..."
docker system prune -f

# Start infrastructure services first
echo "🛠️  Starting infrastructure services..."
echo "   • MongoDB"
echo "   • Redis"
echo "   • Zookeeper"
echo "   • Kafka"
docker-compose up -d mongodb redis zookeeper kafka

# Wait for infrastructure to initialize
echo "⏳ Waiting for infrastructure to initialize (60 seconds)..."
sleep 60

# Start config and discovery servers
echo "🔧 Starting core services..."
echo "   • Config Server (port 8888)"
echo "   • Discovery Server (port 8761)"
docker-compose up -d config-server discovery-server

# Wait for config/discovery to start
echo "⏳ Waiting for config/discovery servers (90 seconds)..."
sleep 90

# Start API Gateway
echo "🌐 Starting API Gateway (port 8080)..."
docker-compose up -d api-gateway
sleep 30

# Start auth service
echo "🔐 Starting Auth Service (port 8081)..."
docker-compose up -d auth-service
sleep 30

# Start other microservices
echo "📱 Starting microservices..."
echo "   • User Service (port 8082)"
echo "   • Wallet Service (port 8083)"
echo "   • Notification Service (port 8085)"
echo "   • Insurance Service (port 8084)"
echo "   • Analytics Service (port 8086)"
echo "   • Partner Service (port 8087)"
docker-compose up -d user-service wallet-service notification-service \
                     insurance-service analytics-service partner-service

# Wait for all services to initialize
echo "⏳ Waiting for all services to initialize (120 seconds)..."
sleep 120

# Check service status
echo ""
echo "✅ Services started! Checking status..."
echo "======================================"

# Function to check service health
check_service() {
  local name=$1
  local port=$2
  local url="http://localhost:$port/actuator/health"

  if curl -s --max-time 5 "$url" | grep -q '"status":"UP"'; then
    echo "✓ $name (localhost:$port) - ✅ UP"
  else
    echo "✗ $name (localhost:$port) - ❌ DOWN"
  fi
}

# Check infrastructure
echo ""
echo "📊 Infrastructure Services:"
check_service "MongoDB" 27017
echo "   Redis (no HTTP check) - check with: docker-compose logs redis"
echo "   Kafka/Zookeeper - check with: docker-compose logs kafka"

# Check Spring Boot services
echo ""
echo "📊 Spring Boot Services:"
services=(
  "Config Server:8888"
  "Discovery Server:8761"
  "API Gateway:8080"
  "Auth Service:8081"
  "User Service:8082"
  "Wallet Service:8083"
  "Notification Service:8085"
  "Insurance Service:8084"
  "Analytics Service:8086"
  "Partner Service:8087"
)

for service in "${services[@]}"; do
  name=$(echo $service | cut -d: -f1)
  port=$(echo $service | cut -d: -f2)
  check_service "$name" "$port"
done

# Display access URLs
echo ""
echo "🌐 Access URLs:"
echo "   • Eureka Dashboard:    http://localhost:8761"
echo "   • API Gateway:         http://localhost:8080"
echo "   • Config Server:       http://localhost:8888"
echo "   • Prometheus:          http://localhost:9090"
echo "   • Grafana:             http://localhost:3000 (admin/admin123)"
echo ""
echo "🔍 Monitoring Commands:"
echo "   • View all logs:       docker-compose logs -f"
echo "   • View specific:       docker-compose logs -f [service-name]"
echo "   • Check containers:    docker-compose ps"
echo "   • Stop all:            docker-compose down"
echo ""
echo "🎉 ToggleCover Platform is ready!"