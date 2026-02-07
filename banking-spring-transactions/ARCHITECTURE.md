# Banking System Architecture

## System Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client Layer                             │
│  (Mobile App, Web Browser, External Systems)                    │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         │ HTTPS/REST
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│                     Load Balancer (Optional)                     │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┼────────────────┐
        ▼                ▼                ▼
┌─────────────┐  ┌─────────────┐  ┌─────────────┐
│  Instance 1 │  │  Instance 2 │  │  Instance N │
│             │  │             │  │             │
│  ┌───────┐  │  │  ┌───────┐  │  │  ┌───────┐  │
│  │ REST  │  │  │  │ REST  │  │  │  │ REST  │  │
│  │ API   │  │  │  │ API   │  │  │  │ API   │  │
│  └───┬───┘  │  │  └───┬───┘  │  │  └───┬───┘  │
│      │      │  │      │      │  │      │      │
│  ┌───▼───┐  │  │  ┌───▼───┐  │  │  ┌───▼───┐  │
│  │Service│  │  │  │Service│  │  │  │Service│  │
│  │ Layer │  │  │  │ Layer │  │  │  │ Layer │  │
│  └───┬───┘  │  │  └───┬───┘  │  │  └───┬───┘  │
│      │      │  │      │      │  │      │      │
│  ┌───▼───┐  │  │  ┌───▼───┐  │  │  ┌───▼───┐  │
│  │  JPA  │  │  │  │  JPA  │  │  │  │  JPA  │  │
│  │Hibernate│ │  │Hibernate│ │  │Hibernate│ │
│  └───┬───┘  │  │  └───┬───┘  │  │  └───┬───┘  │
└──────┼──────┘  └──────┼──────┘  └──────┼──────┘
       │                │                │
       └────────────────┼────────────────┘
                        │
        ┌───────────────┼───────────────┐
        │               │               │
        ▼               ▼               ▼
┌──────────────┐ ┌─────────────┐ ┌──────────────┐
│  Redis       │ │   MySQL     │ │   Redis      │
│  (Cache)     │ │ (Primary)   │ │(Dist. Locks) │
│              │ │             │ │              │
│ • L2 Cache   │ │ • ACID      │ │ • Redisson   │
│ • Spring     │ │ • InnoDB    │ │ • Fair Locks │
│   Cache      │ │ • Indexes   │ │ • Timeouts   │
└──────────────┘ └─────────────┘ └──────────────┘
```

## Data Flow: Money Transfer Transaction

```
1. Client Request
   │
   ▼
2. REST Controller
   │ • Validation (@Valid)
   │ • Exception Handling
   ▼
3. Transfer Service
   │
   ├─→ [Idempotency Check]
   │   │ • Query transaction by idempotency_key
   │   │ • Return existing if found
   │   └─→ Throw DuplicateTransactionException
   │
   ├─→ [Acquire Distributed Locks]
   │   │ • Lock accounts in consistent order
   │   │ • Timeout: 5 seconds
   │   │ • Prevents concurrent transfers
   │   └─→ If failed: throw exception
   │
   ├─→ [@Transactional - BEGIN]
   │   │ Isolation: READ_COMMITTED
   │   │ Timeout: 30 seconds
   │   │
   │   ├─→ [Create Transaction Record]
   │   │   └─→ Status: PENDING
   │   │
   │   ├─→ [Load Accounts with Pessimistic Lock]
   │   │   │ • SELECT ... FOR UPDATE
   │   │   │ • Prevents other transactions from modifying
   │   │   └─→ If not found: AccountNotFoundException
   │   │
   │   ├─→ [Validate Transfer]
   │   │   │ • Check account status
   │   │   │ • Verify sufficient funds
   │   │   └─→ If invalid: throw exception
   │   │
   │   ├─→ [Execute Transfer]
   │   │   │ • fromAccount.debit(amount)
   │   │   │ • toAccount.credit(amount)
   │   │   │ • Update transaction status: PROCESSING
   │   │   └─→ Save accounts (Optimistic lock check)
   │   │
   │   ├─→ [Mark Transaction Complete]
   │   │   └─→ Status: COMPLETED
   │   │
   │   └─→ [Cache Invalidation]
   │       │ • @CacheEvict on both accounts
   │       └─→ Remove from Redis
   │
   └─→ [@Transactional - COMMIT]
       │
       └─→ [Release Distributed Locks]
           └─→ Return response to client
```

## Transaction Management Architecture

### Multi-Layer Concurrency Control

```
┌─────────────────────────────────────────────────────────────┐
│                    Layer 1: Application Layer                │
│                    (Distributed Locking)                     │
│                                                              │
│  Redisson RLock                                             │
│  • Prevents concurrent operations across app instances      │
│  • Fair lock algorithm                                      │
│  • Configurable timeout and lease time                      │
│  • Automatic renewal                                        │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              Layer 2: Database Pessimistic Lock              │
│                    (Row-level Locking)                       │
│                                                              │
│  SELECT ... FOR UPDATE                                      │
│  • @Lock(LockModeType.PESSIMISTIC_WRITE)                   │
│  • Prevents reads and writes by other transactions         │
│  • Released on transaction commit/rollback                 │
│  • InnoDB row-level locks                                  │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│             Layer 3: Optimistic Locking                      │
│                    (Version Field)                           │
│                                                              │
│  @Version Integer version                                   │
│  • Incremented on every update                             │
│  • WHERE version = :oldVersion                             │
│  • Throws OptimisticLockingFailureException if stale       │
│  • Automatic retry with @Retryable                         │
└─────────────────────────────────────────────────────────────┘
```

### Why Three Layers?

1. **Distributed Lock (Layer 1)**
   - Problem: Multiple app instances trying to modify same account
   - Solution: Acquire Redis lock before starting transaction
   - Benefit: Reduces database lock contention

2. **Pessimistic Lock (Layer 2)**
   - Problem: Concurrent transactions within database
   - Solution: SELECT FOR UPDATE locks the row
   - Benefit: Prevents dirty reads and lost updates

3. **Optimistic Lock (Layer 3)**
   - Problem: Version mismatch if lock failed
   - Solution: Version check on update
   - Benefit: Automatic retry mechanism

## Caching Architecture

### Two-Level Cache Strategy

```
┌──────────────────────────────────────────────────────────┐
│                    Application Request                    │
└────────────────────────┬─────────────────────────────────┘
                         │
                         ▼
              ┌──────────────────────┐
              │ Spring Cache         │
              │ Abstraction          │
              └──────────┬───────────┘
                         │
                         ▼
              ┌──────────────────────┐
              │ Check Redis Cache    │
              │ Key: banking:accounts│
              └──────────┬───────────┘
                         │
                ┌────────┴────────┐
                │                 │
            Hit │                 │ Miss
                ▼                 ▼
       ┌─────────────┐   ┌──────────────────┐
       │   Return    │   │ Hibernate Query  │
       │   Cached    │   │                  │
       │   Data      │   └────────┬─────────┘
       └─────────────┘            │
                                  ▼
                         ┌──────────────────┐
                         │ Check L2 Cache   │
                         │ (Hibernate)      │
                         └────────┬─────────┘
                                  │
                         ┌────────┴────────┐
                         │                 │
                     Hit │                 │ Miss
                         ▼                 ▼
                ┌─────────────┐   ┌──────────────┐
                │   Return    │   │  Database    │
                │   Entity    │   │  Query       │
                └──────┬──────┘   └──────┬───────┘
                       │                 │
                       └────────┬────────┘
                                ▼
                       ┌──────────────────┐
                       │ Store in L2      │
                       │ Cache & Redis    │
                       └──────┬───────────┘
                              │
                              ▼
                       ┌──────────────────┐
                       │ Return to Client │
                       └──────────────────┘
```

### Cache Invalidation Strategy

```
On Account Update:
1. @CacheEvict triggered
2. Remove from Redis:
   - banking:accounts:{accountNumber}
   - banking:account-balances:{accountNumber}
   - banking:accounts-with-customer:{accountNumber}
3. Clear Hibernate L2 cache entry
4. Next read will hit database and repopulate caches
```

## Database Schema Design

### Account Table - Optimized for Concurrency

```sql
CREATE TABLE accounts (
    id BIGINT PRIMARY KEY,
    account_number VARCHAR(20) UNIQUE NOT NULL,
    balance DECIMAL(19,4) NOT NULL,
    version INT DEFAULT 0,           -- Optimistic locking
    ...
    INDEX idx_account_number (account_number),  -- Fast lookup
    CONSTRAINT chk_balance CHECK (balance >= 0) -- Data integrity
) ENGINE=InnoDB;
```

### Why These Design Choices?

1. **DECIMAL(19,4) for balance**
   - Exact precision (no floating-point errors)
   - 19 total digits, 4 after decimal
   - Supports amounts up to 999,999,999,999,999.9999

2. **version INT**
   - Optimistic locking column
   - Incremented on every update
   - Prevents lost updates

3. **InnoDB Engine**
   - ACID compliance
   - Row-level locking
   - Foreign key support
   - Crash recovery

4. **Indexes**
   - account_number: Most queries use this
   - customer_id: For joining with customers
   - status: For filtering active accounts
   - Composite indexes for common multi-column queries

## Connection Pool Configuration

### HikariCP Settings

```yaml
hikari:
  maximum-pool-size: 20        # Max connections
  minimum-idle: 5              # Min idle connections
  connection-timeout: 30000    # 30s to get connection
  idle-timeout: 600000         # 10m idle connection timeout
  max-lifetime: 1800000        # 30m max connection lifetime
  auto-commit: false           # Manual transaction control
```

### Why These Values?

- **maximum-pool-size: 20**
  - Formula: (core_count * 2) + effective_spindle_count
  - For 4-core CPU + SSD: (4 * 2) + 4 = 12-20
  - Prevents connection exhaustion

- **auto-commit: false**
  - Let Spring manage transactions
  - Better performance with @Transactional
  - Explicit commit/rollback control

## Error Handling Flow

```
Exception Occurs
    │
    ▼
┌───────────────────────────────────┐
│ GlobalExceptionHandler            │
│ @RestControllerAdvice             │
└────────────┬──────────────────────┘
             │
    ┌────────┴────────┐
    │                 │
    ▼                 ▼
┌─────────┐     ┌──────────────────┐
│Business │     │Technical         │
│Errors   │     │Errors            │
└────┬────┘     └─────┬────────────┘
     │                │
     │                │
     ▼                ▼
• AccountNotFound    • OptimisticLock
• InsufficientFunds  • Timeout
• DuplicateTxn       • Connection
     │                │
     │                │
     ▼                ▼
Return appropriate   Retry or return
HTTP status code     error to client
(404, 400, 409)      (503, 500)
```

## Monitoring Points

### Application Metrics
- Transaction throughput (TPS)
- Average response time
- Error rate
- Cache hit ratio
- Active threads

### Database Metrics
- Connection pool usage
- Active connections
- Query execution time
- Lock wait time
- Deadlock count

### Redis Metrics
- Memory usage
- Hit/miss ratio
- Keys count
- Expired keys
- Evicted keys

## Scalability Considerations

### Horizontal Scaling
```
        Load Balancer
              │
    ┌─────────┼─────────┐
    ▼         ▼         ▼
  App-1    App-2    App-3
    │         │         │
    └────┬────┴────┬────┘
         │         │
         ▼         ▼
    Redis(Lock)  MySQL
    
• Distributed locks enable scaling
• Stateless application design
• Shared cache layer
• Database remains single point
```

### Database Scaling Options
1. **Vertical Scaling**: More CPU/RAM
2. **Read Replicas**: For read-heavy workloads
3. **Sharding**: Partition by customer_id
4. **Connection Pooling**: Already implemented

### Cache Scaling
1. **Redis Cluster**: For high availability
2. **Redis Sentinel**: For automatic failover
3. **Multiple Redis instances**: Shard by key prefix
