#!/bin/bash

echo "==============================================="
echo "Building Banking Kafka System"
echo "==============================================="

# Build common-events first (required dependency)
echo "Building common-events module..."
cd common-events
mvn clean install -DskipTests
if [ $? -ne 0 ]; then
    echo "Failed to build common-events"
    exit 1
fi
cd ..

# Build all services
services=("transaction-service" "account-service" "fraud-detection-service" "notification-service" "audit-service")

for service in "${services[@]}"
do
    echo ""
    echo "Building $service..."
    cd $service
    mvn clean package -DskipTests
    if [ $? -ne 0 ]; then
        echo "Failed to build $service"
        exit 1
    fi
    cd ..
done

echo ""
echo "==============================================="
echo "Build completed successfully!"
echo "==============================================="
echo ""
echo "Next steps:"
echo "1. Start infrastructure: docker-compose up -d"
echo "2. Start services in separate terminals:"
echo "   - cd transaction-service && mvn spring-boot:run"
echo "   - cd account-service && mvn spring-boot:run"
echo "   - cd fraud-detection-service && mvn spring-boot:run"
echo "   - cd notification-service && mvn spring-boot:run"
echo "   - cd audit-service && mvn spring-boot:run"
echo ""
