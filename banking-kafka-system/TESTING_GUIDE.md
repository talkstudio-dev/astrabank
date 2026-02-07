# Setup and Testing Guide

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- Docker and Docker Compose
- Postman or curl for API testing

## Step 1: Start Infrastructure

```bash
# Start Kafka, Zookeeper, and PostgreSQL databases
docker-compose up -d

# Verify all containers are running
docker ps

# Check Kafka UI (optional)
# Open browser: http://localhost:8080
```

## Step 2: Build Projects

```bash
# Build common events module first
cd common-events
mvn clean install

# Build all services
cd ../transaction-service
mvn clean package

cd ../account-service
mvn clean package

cd ../fraud-detection-service
mvn clean package

cd ../notification-service
mvn clean package

cd ../audit-service
mvn clean package
```

## Step 3: Start Services

Open separate terminal windows for each service:

```bash
# Terminal 1 - Transaction Service
cd transaction-service
mvn spring-boot:run

# Terminal 2 - Account Service
cd account-service
mvn spring-boot:run

# Terminal 3 - Fraud Detection Service
cd fraud-detection-service
mvn spring-boot:run

# Terminal 4 - Notification Service
cd notification-service
mvn spring-boot:run

# Terminal 5 - Audit Service
cd audit-service
mvn spring-boot:run
```

## Step 4: Initialize Test Data

First, create some test accounts using the Account Service API:

```bash
# Create source account
curl -X POST http://localhost:8082/api/v1/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC001",
    "customerId": "CUST001",
    "balance": 50000.00,
    "currency": "USD",
    "accountType": "CHECKING"
  }'

# Create destination account
curl -X POST http://localhost:8082/api/v1/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC002",
    "customerId": "CUST002",
    "balance": 10000.00,
    "currency": "USD",
    "accountType": "SAVINGS"
  }'
```

## Step 5: Test Fund Transfer

### Test Case 1: Normal Transfer

```bash
curl -X POST http://localhost:8081/api/v1/transactions/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "sourceAccountId": "ACC001",
    "destinationAccountId": "ACC002",
    "amount": 500.00,
    "currency": "USD",
    "description": "Test transfer",
    "initiatedBy": "CUST001"
  }'
```

**Expected Response:**
```json
{
  "transactionId": "uuid-here",
  "status": "INITIATED",
  "message": "Transfer initiated successfully",
  "timestamp": "2025-01-28T10:30:00"
}
```

### Test Case 2: High Amount Transfer (Triggers Fraud Detection)

```bash
curl -X POST http://localhost:8081/api/v1/transactions/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "sourceAccountId": "ACC001",
    "destinationAccountId": "ACC002",
    "amount": 15000.00,
    "currency": "USD",
    "description": "Large transfer",
    "initiatedBy": "CUST001"
  }'
```

## Step 6: Verify Event Processing

### Check Logs

After submitting transfers, check the logs of each service:

**Transaction Service Logs:**
```
Published transaction event: {eventId} to partition: 0 with offset: 1
Published audit event: {auditId}
Published notification event: {notificationId}
```

**Account Service Logs:**
```
Received transaction event: {eventId}
Transfer completed: 500.00 debited from ACC001, credited to ACC002
Successfully processed transaction event: {eventId}
```

**Fraud Detection Service Logs:**
```
Analyzing transaction for fraud: {transactionId}
Fraud detected for transaction: {transactionId}, severity: HIGH
```

**Notification Service Logs:**
```
Received notification event: {notificationId} for customer: CUST001
Sending EMAIL to customer: Transaction Initiated
Notification sent successfully: {notificationId}
```

**Audit Service Logs:**
```
Received audit event: {auditId} for entity: {transactionId}
Audit log saved successfully: {auditId}
```

### Check Kafka Topics

Using Kafka UI (http://localhost:8080) or kafka console consumer:

```bash
# View transaction events
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic transaction.events \
  --from-beginning

# View fraud alerts
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic fraud.alerts \
  --from-beginning
```

### Check Database

```bash
# Connect to Account DB
docker exec -it postgres-account psql -U account_user -d account_db

# Check account balances
SELECT account_number, balance FROM accounts;

# Connect to Audit DB
docker exec -it postgres-audit psql -U audit_user -d audit_db

# Check audit logs
SELECT audit_id, entity_type, action, performed_by FROM audit_logs;
```

## Event Flow Verification

After a successful transfer, you should see:

1. **Transaction Service**: Creates transaction, publishes events
2. **Account Service**: Updates balances for both accounts
3. **Fraud Detection Service**: Analyzes transaction, publishes alert if suspicious
4. **Notification Service**: Sends notification to customer
5. **Audit Service**: Saves audit trail in database

## Monitoring Kafka

### Check Consumer Lag

```bash
docker exec -it kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 \
  --describe \
  --group account-service-group
```

### List All Topics

```bash
docker exec -it kafka kafka-topics \
  --bootstrap-server localhost:9092 \
  --list
```

## Common Issues and Solutions

### Issue: Service can't connect to Kafka
**Solution:** Ensure Kafka container is running and accessible at localhost:9094

### Issue: Consumer not receiving messages
**Solution:** Check consumer group ID and ensure offset reset is set to "earliest"

### Issue: Duplicate message processing
**Solution:** Verify idempotency implementation and manual acknowledgment

### Issue: Database connection failed
**Solution:** Check PostgreSQL containers are running and ports are not conflicting

## Cleanup

```bash
# Stop all services (Ctrl+C in each terminal)

# Stop and remove Docker containers
docker-compose down

# Remove volumes (optional - deletes all data)
docker-compose down -v
```

## Performance Testing

For load testing, use tools like Apache JMeter or Gatling:

```bash
# Simple load test with curl
for i in {1..100}; do
  curl -X POST http://localhost:8081/api/v1/transactions/transfer \
    -H "Content-Type: application/json" \
    -d '{
      "sourceAccountId": "ACC001",
      "destinationAccountId": "ACC002",
      "amount": 10.00,
      "currency": "USD",
      "description": "Load test '$i'",
      "initiatedBy": "CUST001"
    }' &
done
wait
```

## Key Kafka Patterns Demonstrated

1. **Producer Idempotence**: Ensures exactly-once delivery
2. **Manual Acknowledgment**: Consumer controls when messages are marked as processed
3. **Consumer Groups**: Multiple instances can process messages in parallel
4. **Partitioning**: Messages with same key go to same partition
5. **Error Handling**: Failed messages can be retried or sent to DLQ
6. **Event Sourcing**: Complete audit trail of all events
