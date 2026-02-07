# Complete Project Structure

```
banking-kafka-system/
│
├── pom.xml                          # Parent POM
├── docker-compose.yml               # Infrastructure setup
├── build-all.sh                     # Build script
├── README.md                        # Project overview
├── TESTING_GUIDE.md                 # Testing instructions
├── ARCHITECTURE.md                  # Architecture documentation
│
├── common-events/                   # Shared events module
│   ├── pom.xml
│   └── src/main/java/com/bank/common/events/
│       ├── TransactionEvent.java
│       ├── FraudAlertEvent.java
│       ├── NotificationEvent.java
│       └── AuditEvent.java
│
├── transaction-service/             # Port 8081
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/bank/transaction/
│       │   ├── TransactionServiceApplication.java
│       │   ├── config/
│       │   │   └── KafkaProducerConfig.java
│       │   ├── controller/
│       │   │   └── TransactionController.java
│       │   ├── dto/
│       │   │   ├── TransferRequest.java
│       │   │   └── TransferResponse.java
│       │   ├── model/
│       │   │   └── Transaction.java
│       │   ├── repository/
│       │   │   └── TransactionRepository.java
│       │   └── service/
│       │       ├── TransactionService.java
│       │       └── EventPublisher.java
│       └── resources/
│           └── application.yml
│
├── account-service/                 # Port 8082
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/bank/account/
│       │   ├── AccountServiceApplication.java
│       │   ├── config/
│       │   │   └── KafkaConsumerConfig.java
│       │   ├── listener/
│       │   │   └── TransactionEventListener.java
│       │   ├── model/
│       │   │   └── Account.java
│       │   └── repository/
│       │       └── AccountRepository.java
│       └── resources/
│           └── application.yml
│
├── fraud-detection-service/         # Port 8083
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/bank/fraud/
│       │   ├── FraudDetectionServiceApplication.java
│       │   ├── config/
│       │   │   ├── KafkaConsumerConfig.java
│       │   │   └── KafkaProducerConfig.java
│       │   ├── listener/
│       │   │   └── TransactionFraudListener.java
│       │   └── service/
│       │       └── FraudDetectionService.java
│       └── resources/
│           └── application.yml
│
├── notification-service/            # Port 8084
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/bank/notification/
│       │   ├── NotificationServiceApplication.java
│       │   ├── config/
│       │   │   └── KafkaConsumerConfig.java
│       │   ├── listener/
│       │   │   └── NotificationEventListener.java
│       │   └── service/
│       │       └── NotificationSender.java
│       └── resources/
│           └── application.yml
│
└── audit-service/                   # Port 8085
    ├── pom.xml
    └── src/main/
        ├── java/com/bank/audit/
        │   ├── AuditServiceApplication.java
        │   ├── config/
        │   │   └── KafkaConsumerConfig.java
        │   ├── listener/
        │   │   └── AuditEventListener.java
        │   ├── model/
        │   │   └── AuditLog.java
        │   └── repository/
        │       └── AuditLogRepository.java
        └── resources/
            └── application.yml
```

## Build Order

1. **common-events** (first - dependency for all other services)
2. **transaction-service**
3. **account-service**
4. **fraud-detection-service**
5. **notification-service**
6. **audit-service**

## Port Assignments

| Service | Port |
|---------|------|
| Transaction Service | 8081 |
| Account Service | 8082 |
| Fraud Detection Service | 8083 |
| Notification Service | 8084 |
| Audit Service | 8085 |
| Kafka | 9092 (internal), 9094 (external) |
| Kafka UI | 8080 |
| Zookeeper | 2181 |
| PostgreSQL (Account) | 5432 |
| PostgreSQL (Transaction) | 5433 |
| PostgreSQL (Audit) | 5434 |

## Database Connections

| Service | Database | Port | User | Password |
|---------|----------|------|------|----------|
| Account Service | account_db | 5432 | account_user | account_pass |
| Transaction Service | transaction_db | 5433 | transaction_user | transaction_pass |
| Audit Service | audit_db | 5434 | audit_user | audit_pass |

## Kafka Topics

| Topic | Producers | Consumers | Purpose |
|-------|-----------|-----------|---------|
| transaction.events | Transaction Service | Account Service, Fraud Detection | Transaction lifecycle events |
| notification.events | Transaction Service | Notification Service | Customer notifications |
| fraud.alerts | Fraud Detection Service | (monitoring) | Fraud detection alerts |
| audit.events | Transaction Service | Audit Service | Compliance audit trail |

## Quick Start Commands

```bash
# Build everything
./build-all.sh

# Or manually:
cd common-events && mvn clean install && cd ..
cd transaction-service && mvn clean package && cd ..
cd account-service && mvn clean package && cd ..
cd fraud-detection-service && mvn clean package && cd ..
cd notification-service && mvn clean package && cd ..
cd audit-service && mvn clean package && cd ..

# Start infrastructure
docker-compose up -d

# Start services (in separate terminals)
cd transaction-service && mvn spring-boot:run
cd account-service && mvn spring-boot:run
cd fraud-detection-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
cd audit-service && mvn spring-boot:run
```

## Maven Dependencies Summary

All services depend on:
- Spring Boot 3.2.0
- Java 17
- Lombok
- Spring Kafka
- common-events module

Service-specific dependencies:
- **Transaction/Account/Audit Services**: PostgreSQL, Spring Data JPA
- **Fraud Detection Service**: Redis (optional)
- **Notification Service**: Spring Mail, Thymeleaf (optional)
