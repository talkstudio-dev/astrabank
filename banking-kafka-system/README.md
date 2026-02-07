# Banking Event-Driven System with Kafka and Spring Boot

## Overview
This is a real-world example of asynchronous event processing in a banking system using Apache Kafka and Spring Boot. The system demonstrates how different banking services communicate through events to maintain eventual consistency and achieve loose coupling.

## Architecture

### System Components

1. **Account Service** - Manages customer accounts and balances
2. **Transaction Service** - Processes fund transfers and transactions
3. **Notification Service** - Sends notifications to customers
4. **Fraud Detection Service** - Monitors transactions for suspicious activities
5. **Audit Service** - Maintains audit logs for compliance

### Event Flow

```
Transaction Initiated
    ↓
Transaction Service (Producer)
    ↓
Kafka Topics
    ├─→ account.transactions (Account Service)
    ├─→ transaction.events (Fraud Detection)
    ├─→ notification.events (Notification Service)
    └─→ audit.events (Audit Service)
```

## Use Case: Fund Transfer

When a customer initiates a fund transfer:

1. **Transaction Service** creates and publishes a `TransactionInitiated` event
2. **Account Service** consumes the event and updates account balances
3. **Fraud Detection Service** analyzes the transaction for suspicious patterns
4. **Notification Service** sends SMS/Email notifications to the customer
5. **Audit Service** logs the transaction for compliance and reporting

## Kafka Topics

- `account.transactions` - Account balance updates
- `transaction.events` - Transaction lifecycle events
- `fraud.alerts` - Fraud detection alerts
- `notification.events` - Customer notifications
- `audit.events` - Audit trail events

## Technologies

- Java 17
- Spring Boot 3.2.0
- Spring Kafka
- Apache Kafka 3.6
- PostgreSQL
- Docker & Docker Compose
- Lombok

## Key Features

- **Event Sourcing** - Complete transaction history
- **Idempotency** - Duplicate message handling
- **Dead Letter Queue** - Failed message handling
- **Saga Pattern** - Distributed transaction management
- **Circuit Breaker** - Fault tolerance
- **Retry Mechanism** - Automatic retry with exponential backoff

## Project Structure

```
banking-kafka-system/
├── account-service/
├── transaction-service/
├── notification-service/
├── fraud-detection-service/
├── audit-service/
├── common-events/
└── docker-compose.yml
```
