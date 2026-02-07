# High-Performance Banking System

A production-grade Spring Boot banking application demonstrating best practices for:
- **Transaction Management** (ACID compliance)
- **Redis Caching** (Multi-level caching strategy)
- **Hibernate Optimization** (Second-level cache, pessimistic/optimistic locking)
- **Distributed Locking** (Using Redisson)
- **Performance & Consistency** (Focus on high throughput with data integrity)

## Architecture Overview

### Technology Stack
- **Spring Boot 3.2.1** with Java 17
- **Hibernate 6.x** with MySQL 8.0
- **Redis** for caching and distributed locking
- **Redisson** for distributed lock management
- **HikariCP** for connection pooling

### Key Features

#### 1. Transaction Management
- **Isolation Level**: READ_COMMITTED to prevent dirty reads
- **Optimistic Locking**: Using `@Version` on entities to handle concurrent updates
- **Pessimistic Locking**: Database-level locks for critical balance updates
- **Distributed Locking**: Redis-based locks to prevent concurrent operations across instances
- **Idempotency**: Prevents duplicate transactions using idempotency keys
- **Automatic Retry**: Handles optimistic lock failures with exponential backoff

#### 2. Caching Strategy

##### Multi-Level Cache Architecture
1. **Hibernate Second-Level Cache** (Redis-backed)
   - Caches entities at the persistence layer
   - Reduces database queries for frequently accessed data
   
2. **Spring Cache Abstraction** (Redis)
   - Application-level caching with different TTLs per cache region
   - Cache regions:
     - `accounts`: 5 minutes (frequently updated)
     - `account-balances`: 3 minutes (very frequently updated)
     - `customers`: 10 minutes (rarely updated)
     - `transactions`: 3 minutes

##### Cache Invalidation
- Automatic cache eviction on updates using `@CacheEvict`
- Transaction-aware caching to maintain consistency

#### 3. Hibernate Optimizations

##### Connection Pooling (HikariCP)
```yaml
maximum-pool-size: 20
minimum-idle: 5
connection-timeout: 30000
auto-commit: false  # Critical for transaction management
```

##### Batch Operations
- Batch inserts/updates (batch_size: 20)
- Order inserts/updates for better performance
- Query plan caching (2048 entries)

##### Fetch Strategies
- Lazy loading by default
- Batch fetching to avoid N+1 queries
- JOIN FETCH for explicit eager loading when needed

##### Locking Strategies
```java
// Pessimistic write lock - for exclusive access
@Lock(LockModeType.PESSIMISTIC_WRITE)
Optional<Account> findByAccountNumberWithLock(String accountNumber);

// Optimistic locking - using @Version field
@Version
private Integer version;
```

## Database Schema

### Key Tables

#### Accounts
- **balance**: DECIMAL(19,4) with CHECK constraint (>= 0)
- **version**: INT for optimistic locking
- Indexes: account_number, customer_id, status, account_type

#### Transactions
- **idempotency_key**: Prevents duplicate transactions
- **transaction_reference**: Unique identifier for tracking
- **version**: Optimistic locking
- Indexes: transaction_ref, from/to accounts, status, created_at

#### Audit Trail
- transaction_audit_log table for compliance
- Separate transaction (REQUIRES_NEW) to ensure logging even on failure

## Transaction Flow Example

### Money Transfer Process

1. **Request Validation**
   ```java
   @Valid @RequestBody TransferRequest request
   ```

2. **Idempotency Check**
   - Check if transaction already processed using idempotency key
   - Prevents duplicate transfers on retry

3. **Distributed Locking**
   ```java
   RLock lock1 = redissonClient.getLock("account:lock:" + accountNumber);
   lock1.tryLock(5, 10, TimeUnit.SECONDS);
   ```
   - Acquires locks in consistent order to prevent deadlocks
   - Timeout mechanism to prevent indefinite waiting

4. **Database Transaction**
   ```java
   @Transactional(isolation = Isolation.READ_COMMITTED, timeout = 30)
   ```
   - Loads accounts with pessimistic write lock
   - Prevents concurrent modifications at database level

5. **Business Logic Execution**
   ```java
   fromAccount.debit(amount);  // Validates and updates balance
   toAccount.credit(amount);   // Validates and updates balance
   ```

6. **Optimistic Locking Check**
   - On save, Hibernate checks if `version` field changed
   - Throws `OptimisticLockingFailureException` if stale data detected

7. **Cache Invalidation**
   ```java
   @CacheEvict(value = "accounts", key = "#accountNumber")
   ```
   - Removes affected accounts from cache

8. **Audit Logging**
   - Logs in separate transaction (REQUIRES_NEW)
   - Ensures audit trail even if main transaction fails

9. **Retry Mechanism**
   ```java
   @Retryable(
       retryFor = {OptimisticLockingFailureException.class},
       maxAttempts = 3,
       backoff = @Backoff(delay = 100, multiplier = 2)
   )
   ```

## Performance Optimizations

### 1. Database Level
- **Proper Indexing**: All foreign keys and frequently queried columns
- **Connection Pooling**: HikariCP with optimized settings
- **Batch Operations**: Reduces round trips to database
- **Query Plan Caching**: Reuses execution plans

### 2. Application Level
- **Lazy Loading**: Only fetch data when needed
- **Batch Fetching**: Prevents N+1 query problem
- **DTO Projection**: Return only required fields
- **Read-Only Transactions**: `@Transactional(readOnly = true)` for queries

### 3. Caching Level
- **Multi-Tier Strategy**: Hibernate L2 cache + Spring cache
- **Granular TTLs**: Different expiration times per data type
- **Cache Warming**: Pre-populate frequently accessed data
- **Smart Invalidation**: Only clear affected cache entries

### 4. Concurrency Control
- **Distributed Locks**: Prevents conflicts across instances
- **Optimistic Locking**: Allows concurrent reads, detects conflicting writes
- **Pessimistic Locking**: Used only for critical sections (balance updates)

## API Endpoints

### Transfer Money
```bash
POST /api/v1/banking/transfer
Content-Type: application/json

{
  "fromAccountNumber": "ACC0000001",
  "toAccountNumber": "ACC0000002",
  "amount": 100.50,
  "description": "Payment for services",
  "idempotencyKey": "unique-key-123"
}
```

### Deposit Money
```bash
POST /api/v1/banking/deposit?accountNumber=ACC0000001&amount=500.00&description=Salary
```

### Get Account Details
```bash
GET /api/v1/banking/accounts/ACC0000001
```

### Get Account Balance
```bash
GET /api/v1/banking/accounts/ACC0000001/balance
```

## Setup Instructions

### Prerequisites
- Java 17+
- MySQL 8.0+
- Redis 6.0+
- Maven 3.6+

### Database Setup
```sql
mysql -u root -p < schema.sql
```

### Redis Setup
```bash
redis-server
```

### Application Configuration
Update `application.yml` with your database credentials:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/banking_db
    username: your_username
    password: your_password
```

### Run Application
```bash
mvn clean install
mvn spring-boot:run
```

## Testing Scenarios

### Concurrent Transfer Test
```bash
# Terminal 1
curl -X POST http://localhost:8080/api/v1/banking/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC0000001",
    "toAccountNumber": "ACC0000002",
    "amount": 50.00,
    "idempotencyKey": "test-1"
  }'

# Terminal 2 (same idempotency key - should fail)
curl -X POST http://localhost:8080/api/v1/banking/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC0000001",
    "toAccountNumber": "ACC0000002",
    "amount": 50.00,
    "idempotencyKey": "test-1"
  }'
```

### Cache Performance Test
```bash
# First call - database hit
time curl http://localhost:8080/api/v1/banking/accounts/ACC0000001

# Second call - cache hit (should be much faster)
time curl http://localhost:8080/api/v1/banking/accounts/ACC0000001
```

## Monitoring

### Actuator Endpoints
- `/actuator/health` - Application health
- `/actuator/metrics` - Application metrics
- `/actuator/caches` - Cache statistics

### Key Metrics to Monitor
1. **Transaction throughput** (transactions/second)
2. **Cache hit ratio** (should be > 80%)
3. **Database connection pool usage**
4. **Lock acquisition time**
5. **Optimistic lock failure rate**
6. **Average transaction duration**

## Best Practices Demonstrated

1. ✅ **ACID Compliance**: Full transaction support with proper isolation
2. ✅ **Idempotency**: Safe retries using idempotency keys
3. ✅ **Distributed Locking**: Prevents race conditions across instances
4. ✅ **Optimistic Locking**: Efficient concurrent access with conflict detection
5. ✅ **Pessimistic Locking**: Used sparingly for critical sections
6. ✅ **Multi-Level Caching**: Hibernate L2 + Spring cache
7. ✅ **Proper Indexing**: All foreign keys and query columns
8. ✅ **Connection Pooling**: Optimized HikariCP configuration
9. ✅ **Batch Operations**: Reduces database round trips
10. ✅ **N+1 Prevention**: Batch fetching and JOIN FETCH
11. ✅ **Error Handling**: Comprehensive exception handling
12. ✅ **Audit Trail**: Separate transaction for audit logs
13. ✅ **Validation**: Bean validation on DTOs
14. ✅ **DTO Pattern**: Separates persistence from API layer

## Common Pitfalls Avoided

❌ **Lost Updates**: Prevented by optimistic locking with @Version
❌ **Phantom Reads**: Prevented by READ_COMMITTED isolation
❌ **Deadlocks**: Prevented by consistent lock ordering
❌ **Race Conditions**: Prevented by distributed locking
❌ **Cache Inconsistency**: Prevented by transaction-aware caching
❌ **N+1 Queries**: Prevented by batch fetching
❌ **Connection Leaks**: Prevented by proper connection management
❌ **Duplicate Transactions**: Prevented by idempotency keys

## Production Considerations

### Scalability
- **Horizontal Scaling**: Distributed locks enable multi-instance deployment
- **Database Sharding**: Can partition by customer_id or account_number
- **Read Replicas**: Use for read-only queries

### High Availability
- **Redis Cluster**: For cache and lock redundancy
- **Database Replication**: Master-slave configuration
- **Circuit Breakers**: Handle downstream service failures

### Security
- **Input Validation**: Bean validation on all inputs
- **SQL Injection**: Prevented by using prepared statements
- **Authentication**: Add Spring Security (not included in this example)
- **Encryption**: TLS for data in transit, encryption at rest

## License
This is an example project for educational purposes.
