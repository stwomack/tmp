#!/bin/bash

echo "=========================================="
echo "Temporal Azure Infrastructure Provisioning"
echo "=========================================="
echo ""

# Check if Docker is running
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker is not running. Please start Docker and try again."
    exit 1
fi

# Start Temporal with Docker Compose
echo "📦 Starting Temporal server..."
docker-compose up -d

echo ""
echo "⏳ Waiting for Temporal to be ready..."
sleep 10

# Check if Temporal is healthy
until docker exec temporal tctl --address temporal:7233 cluster health 2>/dev/null; do
    echo "   Still waiting for Temporal..."
    sleep 5
done

echo ""
echo "✅ Temporal server is ready!"
echo ""
echo "🌐 Temporal UI: http://localhost:8233"
echo ""

# Build the application
echo "🔨 Building the application..."
mvn clean package -DskipTests

echo ""
echo "🚀 Starting the application..."
echo ""

# Run the application
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Cleanup on exit
trap 'docker-compose down' EXIT
