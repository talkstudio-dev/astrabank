# Architecture Deep Dive and Best Practices

## System Architecture

### Event-Driven Architecture Benefits

1. **Loose Coupling**: Services communicate through events, not direct calls
2. **Scalability**: Each service can scale independently
3. **Resilience**: Service failures don't cascade
4. **Auditability**: Complete event history for compliance
5. **Flexibility**: Easy to add new consumers without changing producers

### Component Interactions

```
┌─────────────────────────────────────────────────────────────────┐
│                         CLIENT (REST API)                       │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                    TRANSACTION SERVICE (Port 8081)              │
│  - Receives transfer requests                                   │
│  - Creates transaction records                                  │
│  - Publishes events to Kafka                                    │
└──────────────┬──────────────┬──────────────┬────────────────────┘
               │              │              │
               ▼              ▼              ▼
        ┌──────────────────────────────────────────┐
        │            APACHE KAFKA CLUSTER          │
        │  ┌────────────────────────────────────┐  │
        │  │ transaction.events  (3 partitions) │  │
        │  │ notification.events (3 partitions) │  │
        │  │ fraud.alerts       (3 partitions)  │  │
        │  │ audit.events       (3 partitions)  │  │
        │  └────────────────────────────────────┘  │
        └───┬──────────┬──────────┬────────────┬───┘
            │          │          │            │
            ▼          ▼          ▼            ▼
┌──────────────┐ ┌───────────┐ ┌─────────┐ ┌──────────┐
│   ACCOUNT    │ │   FRAUD   │ │ NOTIF.  │ │  AUDIT   │
│   SERVICE    │ │ DETECTION │ │ SERVICE │ │ SERVICE  │
│ (Port 8082)  │ │  SERVICE  │ │         │ │          │
│              │ │           │ │         │ │          │
│ Updates      │ │ Analyzes  │ │ Sends   │ │ Stores   │
│ balances     │ │ patterns  │ │ alerts  │ │ history  │
└──────┬───────┘ └─────┬─────┘ └─────────┘ └────┬─────┘
       │               │                         │
       ▼               ▼                         ▼
┌─────────────┐ ┌─────────────┐         ┌──────────────┐
│ PostgreSQL  │ │  In-Memory  │         │  PostgreSQL  │
│ Account DB  │ │  Analysis   │         │   Audit DB   │
└─────────────┘ └─────────────┘         └──────────────┘
```

## Key Design Patterns

### 1. Saga Pattern for Distributed Transactions

The system uses a choreography-based saga where each service reacts to events:

```
Transaction Initiated
    ↓
Account Service: Debit source account
    ↓
Account Service: Credit destination account
    ↓
Fraud Detection: Analyze transaction
    ↓ (if fraud detected)
Account Service: Reverse transaction
```

**Compensation Logic:**
```java
// If fraud detected after account update
if (fraudDetected) {
    publishEvent(new ReverseTransactionEvent());
}

// Account service listens and reverses
@KafkaListener(topics = "reverse.transaction")
public void reverseTransaction(ReverseTransactionEvent event) {
    // Reverse the debit and credit operations
}
```

### 2. Idempotency Pattern

Ensures duplicate messages don't cause duplicate processing:

```java
@Service
public class IdempotentTransactionService {
    
    private final ConcurrentHashMap<String, Boolean> processedEvents = 
        new ConcurrentHashMap<>();
    
    public void processTransaction(TransactionEvent event) {
        String idempotencyKey = event.getSagaId();
        
        if (processedEvents.containsKey(idempotencyKey)) {
            log.info("Event already processed: {}", idempotencyKey);
            return;
        }
        
        // Process transaction
        doProcessing(event);
        
        // Mark as processed
        processedEvents.put(idempotencyKey, true);
    }
}
```

### 3. Dead Letter Queue (DLQ) Pattern

For handling failed messages:

```java
@Configuration
public class KafkaErrorHandlingConfig {
    
    @Bean
    public KafkaListenerContainerFactory<?> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
            new ConcurrentKafkaListenerContainerFactory<>();
        
        // Configure error handler
        factory.setCommonErrorHandler(new DefaultErrorHandler(
            new DeadLetterPublishingRecoverer(kafkaTemplate),
            new FixedBackOff(1000L, 3L)  // 3 retries with 1 second interval
        ));
        
        return factory;
    }
}
```

### 4. Circuit Breaker Pattern

Prevents cascading failures:

```java
@Service
public class ResilientNotificationService {
    
    private final CircuitBreaker circuitBreaker = CircuitBreaker.ofDefaults("notification");
    
    public void sendNotification(NotificationEvent event) {
        Try.ofSupplier(CircuitBreaker.decorateSupplier(circuitBreaker, () -> {
            return externalNotificationService.send(event);
        }))
        .onFailure(throwable -> log.error("Circuit breaker opened", throwable))
        .get();
    }
}
```

## Kafka Configuration Best Practices

### Producer Configuration

```yaml
spring:
  kafka:
    producer:
      # Idempotence ensures exactly-once delivery
      enable.idempotence: true
      
      # Wait for all replicas to acknowledge
      acks: all
      
      # Number of retries
      retries: 3
      
      # Max in-flight requests (must be <= 5 for idempotence)
      max.in.flight.requests.per.connection: 5
      
      # Compression for better network utilization
      compression.type: snappy
      
      # Batching for better throughput
      batch.size: 16384
      linger.ms: 10
```

### Consumer Configuration

```yaml
spring:
  kafka:
    consumer:
      # Manual commit for better control
      enable.auto.commit: false
      
      # Start from earliest if no offset
      auto.offset.reset: earliest
      
      # Session timeout
      session.timeout.ms: 30000
      
      # Max poll records per batch
      max.poll.records: 100
      
      # Isolation level for transactional reads
      isolation.level: read_committed
```

## Scaling Strategies

### 1. Horizontal Scaling

```bash
# Run multiple instances of account service
java -jar account-service.jar --server.port=8082
java -jar account-service.jar --server.port=8083
java -jar account-service.jar --server.port=8084
```

Kafka automatically distributes partitions among consumers in the same group.

### 2. Partition Strategy

```java
// Custom partitioner for better distribution
public class AccountPartitioner implements Partitioner {
    
    @Override
    public int partition(String topic, Object key, byte[] keyBytes, 
                        Object value, byte[] valueBytes, Cluster cluster) {
        // Partition by account ID to ensure ordering
        String accountId = (String) key;
        int numPartitions = cluster.partitionCountForTopic(topic);
        return Math.abs(accountId.hashCode()) % numPartitions;
    }
}
```

### 3. Database Sharding

```java
// Shard accounts by region
public interface AccountRepository extends JpaRepository<Account, String> {
    
    @Query("SELECT a FROM Account a WHERE a.region = :region")
    List<Account> findByRegion(@Param("region") String region);
}
```

## Monitoring and Observability

### 1. Metrics Collection

```java
@Service
public class MetricsCollector {
    
    private final MeterRegistry meterRegistry;
    
    public void recordTransactionProcessed(String service) {
        Counter.builder("transactions.processed")
            .tag("service", service)
            .register(meterRegistry)
            .increment();
    }
    
    public void recordProcessingTime(String service, long duration) {
        Timer.builder("transaction.processing.time")
            .tag("service", service)
            .register(meterRegistry)
            .record(duration, TimeUnit.MILLISECONDS);
    }
}
```

### 2. Distributed Tracing

```java
// Add correlation ID to all events
public class TraceableEvent {
    private String correlationId = MDC.get("correlationId");
    private String spanId = UUID.randomUUID().toString();
}

// Set in MDC for logging
MDC.put("correlationId", event.getCorrelationId());
```

### 3. Health Checks

```java
@Component
public class KafkaHealthIndicator implements HealthIndicator {
    
    private final KafkaTemplate<String, ?> kafkaTemplate;
    
    @Override
    public Health health() {
        try {
            kafkaTemplate.send("health-check", "ping").get(1, TimeUnit.SECONDS);
            return Health.up().build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
```

## Security Best Practices

### 1. Event Encryption

```java
@Configuration
public class KafkaSecurityConfig {
    
    @Bean
    public ProducerFactory<String, Object> secureProducerFactory() {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.SECURITY_PROTOCOL_CONFIG, "SSL");
        config.put(SslConfigs.SSL_KEYSTORE_LOCATION_CONFIG, "/path/to/keystore");
        config.put(SslConfigs.SSL_KEYSTORE_PASSWORD_CONFIG, "password");
        return new DefaultKafkaProducerFactory<>(config);
    }
}
```

### 2. Data Masking in Logs

```java
public class MaskedTransactionEvent extends TransactionEvent {
    
    @Override
    public String toString() {
        return "TransactionEvent{" +
            "id=" + id +
            ", accountId=" + maskAccountId(accountId) +
            ", amount=" + amount +
            "}";
    }
    
    private String maskAccountId(String accountId) {
        return "***" + accountId.substring(accountId.length() - 4);
    }
}
```

## Testing Strategies

### 1. Integration Testing with Embedded Kafka

```java
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"transaction.events"})
class TransactionServiceIntegrationTest {
    
    @Autowired
    private KafkaTemplate<String, TransactionEvent> kafkaTemplate;
    
    @Test
    void shouldPublishTransactionEvent() {
        // Test implementation
    }
}
```

### 2. Contract Testing

```java
@AutoConfigureMessageVerifier
class TransactionEventContractTest {
    
    @Test
    void shouldProduceValidTransactionEvent() {
        // Verify event schema matches contract
    }
}
```

## Performance Optimization

### 1. Batch Processing

```java
@KafkaListener(topics = "transaction.events")
public void processBatch(List<TransactionEvent> events) {
    List<Account> accountsToUpdate = new ArrayList<>();
    
    for (TransactionEvent event : events) {
        Account account = processEvent(event);
        accountsToUpdate.add(account);
    }
    
    // Batch save
    accountRepository.saveAll(accountsToUpdate);
}
```

### 2. Connection Pooling

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
```

### 3. Caching

```java
@Service
public class AccountService {
    
    @Cacheable(value = "accounts", key = "#accountId")
    public Account getAccount(String accountId) {
        return accountRepository.findById(accountId).orElseThrow();
    }
}
```

## Production Readiness Checklist

- [ ] Configure proper replication factor (min 3)
- [ ] Set up monitoring and alerting
- [ ] Implement circuit breakers
- [ ] Configure DLQ for failed messages
- [ ] Enable SSL/TLS encryption
- [ ] Set up backup and disaster recovery
- [ ] Implement rate limiting
- [ ] Configure proper log retention
- [ ] Set up distributed tracing
- [ ] Implement health checks
- [ ] Configure auto-scaling policies
- [ ] Test failure scenarios
- [ ] Document runbooks
- [ ] Set up continuous deployment
- [ ] Configure proper ACLs
