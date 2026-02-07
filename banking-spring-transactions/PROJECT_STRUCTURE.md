# Banking System - Project Structure

## 📁 Project Overview

This is a production-grade Spring Boot banking application with 28 files demonstrating enterprise best practices.

## 📂 File Structure

```
banking-app/
│
├── 📄 Configuration Files
│   ├── pom.xml                      # Maven dependencies and build config
│   ├── application.yml              # Spring Boot configuration
│   ├── redisson.yaml                # Redisson distributed lock config
│   └── docker-compose.yml           # Docker services (MySQL, Redis)
│
├── 🗄️ Database
│   └── schema.sql                   # Database schema with sample data
│
├── 🏗️ Entity Layer (JPA/Hibernate)
│   ├── Customer.java                # Customer entity with L2 cache
│   ├── Account.java                 # Account entity with optimistic locking
│   └── Transaction.java             # Transaction entity with audit trail
│
├── 📊 Repository Layer (Data Access)
│   ├── CustomerRepository.java      # Customer data access with caching
│   ├── AccountRepository.java       # Account queries with locking strategies
│   └── TransactionRepository.java   # Transaction queries with pagination
│
├── 💼 Service Layer (Business Logic)
│   ├── TransferService.java         # Transfer logic with distributed locking
│   ├── AccountService.java          # Account operations with Redis cache
│   └── TransactionAuditService.java # Audit logging (REQUIRES_NEW)
│
├── 🌐 Controller Layer (REST API)
│   └── BankingController.java       # REST endpoints with validation
│
├── 📦 DTO Layer (Data Transfer Objects)
│   ├── TransferRequest.java         # Transfer request with validation
│   ├── TransferResponse.java        # Transfer response DTO
│   └── AccountDTO.java              # Account response DTO
│
├── ⚙️ Configuration
│   ├── RedisCacheConfig.java        # Redis cache configuration
│   └── BankingSystemApplication.java # Spring Boot main class
│
├── ❌ Exception Handling
│   ├── AccountNotFoundException.java
│   ├── InsufficientFundsException.java
│   ├── DuplicateTransactionException.java
│   └── GlobalExceptionHandler.java  # Global REST exception handler
│
└── 📚 Documentation
    ├── README.md                    # Comprehensive project documentation
    ├── QUICKSTART.md                # 5-minute setup guide
    ├── ARCHITECTURE.md              # System architecture diagrams
    └── PERFORMANCE_TESTING.md       # Load testing guide

```

## 🎯 Key Features by File

### Core Business Logic
- **TransferService.java** (392 lines)
  - Distributed locking with Redisson
  - Pessimistic + optimistic locking
  - Idempotency support
  - Automatic retry mechanism
  - Multi-account transfers

- **AccountService.java** (125 lines)
  - Multi-level caching (Redis + Hibernate L2)
  - Cache invalidation strategies
  - Read-only optimization
  - Separate cache regions

### Data Layer
- **Account.java** (121 lines)
  - Optimistic locking with @Version
  - Business validation in entity
  - Hibernate second-level cache
  - Dynamic update optimization

- **AccountRepository.java** (52 lines)
  - Pessimistic locking queries
  - Cache-aware queries
  - N+1 query prevention

### Infrastructure
- **schema.sql** (72 lines)
  - Proper indexing strategy
  - Foreign key constraints
  - CHECK constraints for data integrity
  - Sample data for testing

- **application.yml** (102 lines)
  - HikariCP connection pool tuning
  - Hibernate batch operations
  - Redis cache configuration
  - Transaction timeout settings

## 📈 Complexity Metrics

| Category | Files | Lines of Code | Key Features |
|----------|-------|---------------|--------------|
| Entities | 3 | ~300 | L2 cache, optimistic locking |
| Repositories | 3 | ~150 | Pessimistic locking, caching |
| Services | 3 | ~500 | Distributed locks, transactions |
| Controllers | 1 | ~115 | REST API, validation |
| DTOs | 3 | ~60 | Bean validation |
| Config | 2 | ~120 | Redis, cache manager |
| Exception | 4 | ~150 | Global error handling |
| Documentation | 4 | ~2000 | Architecture, testing, guides |
| **Total** | **28** | **~3500** | Production-ready |

## 🔑 Key Technologies Used

### Backend Framework
- Spring Boot 3.2.1
- Spring Data JPA
- Spring Cache Abstraction
- Spring Retry

### Database
- MySQL 8.0 with InnoDB
- Hibernate 6.x
- HikariCP Connection Pool

### Caching
- Redis 7.0
- Redisson 3.25.2 (distributed locks)
- Caffeine (local cache)

### Build & Deployment
- Maven 3.6+
- Docker Compose
- Java 17

## 🚀 Getting Started

1. **Quick Start** (5 minutes)
   ```bash
   docker-compose up -d
   mvn spring-boot:run
   curl http://localhost:8080/api/v1/banking/health
   ```

2. **Read Documentation**
   - Start with `QUICKSTART.md`
   - Then `README.md` for details
   - `ARCHITECTURE.md` for design
   - `PERFORMANCE_TESTING.md` for testing

3. **Key Files to Review**
   - `TransferService.java` - Core business logic
   - `schema.sql` - Database design
   - `application.yml` - Configuration tuning

## 💡 Learning Points

### Transaction Management
- ✅ ACID compliance with proper isolation levels
- ✅ Optimistic + pessimistic locking combination
- ✅ Distributed locking across instances
- ✅ Idempotency for safe retries
- ✅ Automatic retry on conflicts

### Performance Optimization
- ✅ Multi-level caching (L2 + Redis)
- ✅ Connection pooling with HikariCP
- ✅ Batch operations for bulk updates
- ✅ Proper indexing strategy
- ✅ N+1 query prevention

### Data Consistency
- ✅ Version fields for optimistic locking
- ✅ Database constraints (CHECK, FK)
- ✅ Pessimistic locks for critical sections
- ✅ Transaction isolation levels
- ✅ Audit trail with separate transactions

### Production Readiness
- ✅ Comprehensive error handling
- ✅ Bean validation on inputs
- ✅ Actuator endpoints for monitoring
- ✅ Docker Compose for easy deployment
- ✅ Extensive documentation

## 📊 Package Organization

```
com.banking
├── config/              # Configuration classes
├── controller/          # REST controllers
├── dto/                # Data Transfer Objects
├── entity/             # JPA entities
├── exception/          # Custom exceptions
├── repository/         # Data access layer
└── service/            # Business logic layer
```

## 🔍 Code Quality Features

- **Lombok**: Reduces boilerplate code
- **Bean Validation**: Input validation with annotations
- **Global Exception Handler**: Centralized error handling
- **DTO Pattern**: Separates API from domain model
- **Builder Pattern**: Clean object construction
- **Proper Logging**: SLF4J with structured logging

## 🎓 Enterprise Patterns Demonstrated

1. **Repository Pattern**: Data access abstraction
2. **Service Layer Pattern**: Business logic separation
3. **DTO Pattern**: API/domain separation
4. **Builder Pattern**: Object construction
5. **Factory Pattern**: Cache configuration
6. **Strategy Pattern**: Different locking strategies
7. **Template Method**: Transaction template

## 📝 API Endpoints Summary

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/banking/transfer` | Transfer money |
| POST | `/api/v1/banking/deposit` | Deposit money |
| GET | `/api/v1/banking/accounts/{number}` | Get account |
| GET | `/api/v1/banking/accounts/{number}/balance` | Get balance |
| GET | `/api/v1/banking/health` | Health check |

## 🔧 Configuration Highlights

### Database Connection Pool
```yaml
maximum-pool-size: 20
auto-commit: false
connection-timeout: 30000
```

### Redis Cache
```yaml
time-to-live: 600000  # 10 minutes
cache-null-values: false
use-key-prefix: true
```

### Transaction Management
```yaml
timeout: 30  # seconds
isolation: READ_COMMITTED
retry-max-attempts: 3
```

## 📈 Performance Targets

- **Throughput**: > 1000 TPS
- **Response Time**: < 100ms (p95)
- **Cache Hit Ratio**: > 85%
- **Lock Acquisition**: < 50ms
- **Connection Pool Usage**: < 80%

---

**Total Project Size**: 28 files, ~3500 lines of code, production-ready
**Documentation**: ~2000 lines across 4 comprehensive guides
**Test Coverage**: Scenarios for concurrency, caching, and consistency
