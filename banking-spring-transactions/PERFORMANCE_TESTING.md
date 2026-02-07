# Performance Testing Guide

## Overview
This guide covers performance testing strategies for the banking system with focus on concurrency, caching, and transaction throughput.

## Key Performance Indicators (KPIs)

### Target Metrics
- **Transaction Throughput**: > 1000 TPS (transactions per second)
- **Response Time**: < 100ms (p95)
- **Cache Hit Ratio**: > 85%
- **Database Connection Pool Usage**: < 80%
- **Lock Acquisition Time**: < 50ms
- **Optimistic Lock Failure Rate**: < 5%

## Test Scenarios

### 1. Baseline Performance Test

**Objective**: Measure system performance under normal load

```bash
# Using Apache Bench (ab)
ab -n 1000 -c 10 http://localhost:8080/api/v1/banking/accounts/ACC0000001
```

**Expected Results**:
- First 10 requests: ~50-100ms (database hits)
- Subsequent requests: ~5-10ms (cache hits)
- Cache hit ratio: > 90%

### 2. Concurrent Transfer Test

**Objective**: Test transaction consistency under concurrent load

```bash
# Create test script: concurrent_transfer.sh
#!/bin/bash

for i in {1..100}; do
  curl -X POST http://localhost:8080/api/v1/banking/transfer \
    -H "Content-Type: application/json" \
    -d "{
      \"fromAccountNumber\": \"ACC0000001\",
      \"toAccountNumber\": \"ACC0000002\",
      \"amount\": 10.00,
      \"description\": \"Test transfer $i\",
      \"idempotencyKey\": \"test-$i\"
    }" &
done

wait
echo "All transfers completed"
```

**Validation**:
```sql
-- Check final balances are correct
SELECT account_number, balance FROM accounts 
WHERE account_number IN ('ACC0000001', 'ACC0000002');

-- Verify all transactions completed
SELECT status, COUNT(*) FROM transactions 
GROUP BY status;
```

### 3. Cache Performance Test

**Test Cache Hit Ratio**:

```bash
#!/bin/bash

# Clear Redis cache
redis-cli FLUSHALL

# First batch - will hit database
echo "First batch (database hits)..."
for i in {1..100}; do
  time curl -s http://localhost:8080/api/v1/banking/accounts/ACC0000001 > /dev/null
done

# Second batch - should hit cache
echo "Second batch (cache hits)..."
for i in {1..100}; do
  time curl -s http://localhost:8080/api/v1/banking/accounts/ACC0000001 > /dev/null
done
```

**Check Cache Statistics**:
```bash
curl http://localhost:8080/actuator/caches
```

### 4. Stress Test - Lock Contention

**Objective**: Test distributed locking under high contention

```bash
#!/bin/bash

# Multiple transfers on same account simultaneously
for i in {1..50}; do
  curl -X POST http://localhost:8080/api/v1/banking/transfer \
    -H "Content-Type: application/json" \
    -d "{
      \"fromAccountNumber\": \"ACC0000001\",
      \"toAccountNumber\": \"ACC0000003\",
      \"amount\": 5.00,
      \"idempotencyKey\": \"stress-$i\"
    }" &
    
  curl -X POST http://localhost:8080/api/v1/banking/transfer \
    -H "Content-Type: application/json" \
    -d "{
      \"fromAccountNumber\": \"ACC0000001\",
      \"toAccountNumber\": \"ACC0000004\",
      \"amount\": 5.00,
      \"idempotencyKey\": \"stress-b-$i\"
    }" &
done

wait
```

**Monitor**:
- Lock acquisition time
- Number of retries due to optimistic lock failures
- Transaction success rate

### 5. Idempotency Test

**Objective**: Verify duplicate transaction prevention

```bash
#!/bin/bash

IDEMPOTENCY_KEY="test-duplicate-$(date +%s)"

# Send same request 5 times
for i in {1..5}; do
  curl -X POST http://localhost:8080/api/v1/banking/transfer \
    -H "Content-Type: application/json" \
    -d "{
      \"fromAccountNumber\": \"ACC0000001\",
      \"toAccountNumber\": \"ACC0000002\",
      \"amount\": 100.00,
      \"idempotencyKey\": \"$IDEMPOTENCY_KEY\"
    }"
  echo ""
done
```

**Expected**:
- First request: SUCCESS (201 Created)
- Subsequent requests: CONFLICT (409) with duplicate transaction error

### 6. Database Connection Pool Test

**Objective**: Verify connection pool handles high concurrency

```bash
#!/bin/bash

# Simulate 100 concurrent long-running transactions
for i in {1..100}; do
  curl -X POST http://localhost:8080/api/v1/banking/transfer \
    -H "Content-Type: application/json" \
    -d "{
      \"fromAccountNumber\": \"ACC000000$((i % 4 + 1))\",
      \"toAccountNumber\": \"ACC000000$(((i + 1) % 4 + 1))\",
      \"amount\": 1.00,
      \"idempotencyKey\": \"pool-test-$i\"
    }" &
done

wait
```

**Monitor HikariCP Metrics**:
```bash
curl http://localhost:8080/actuator/metrics/hikaricp.connections.active
curl http://localhost:8080/actuator/metrics/hikaricp.connections.pending
```

## JMeter Test Plan

### Setup
1. Install Apache JMeter
2. Create Thread Group with:
   - Number of Threads: 100
   - Ramp-up Period: 10 seconds
   - Loop Count: 10

### HTTP Request Samplers

#### Transfer Request
```
Method: POST
Path: /api/v1/banking/transfer
Body:
{
  "fromAccountNumber": "ACC0000001",
  "toAccountNumber": "ACC0000002",
  "amount": 10.00,
  "description": "JMeter test",
  "idempotencyKey": "${__UUID}"
}
```

#### Get Account Request
```
Method: GET
Path: /api/v1/banking/accounts/ACC0000001
```

### Assertions
- Response Code: 200/201
- Response Time < 200ms
- JSON response validation

## Monitoring During Tests

### Database Monitoring

```sql
-- Active connections
SHOW PROCESSLIST;

-- Transaction locks
SELECT * FROM performance_schema.data_locks;

-- Slow queries
SELECT * FROM mysql.slow_log ORDER BY query_time DESC LIMIT 10;

-- Table statistics
SELECT * FROM information_schema.innodb_metrics 
WHERE name LIKE 'lock%';
```

### Redis Monitoring

```bash
# Monitor Redis operations in real-time
redis-cli MONITOR

# Get Redis info
redis-cli INFO

# Check cache keys
redis-cli KEYS "banking:*"

# Check memory usage
redis-cli INFO memory
```

### Application Metrics

```bash
# JVM metrics
curl http://localhost:8080/actuator/metrics/jvm.memory.used
curl http://localhost:8080/actuator/metrics/jvm.threads.live

# Custom metrics
curl http://localhost:8080/actuator/metrics/http.server.requests

# Cache statistics
curl http://localhost:8080/actuator/caches
```

## Performance Optimization Checklist

### Database Level
- ✅ Proper indexes on all foreign keys
- ✅ Composite indexes for common queries
- ✅ Regular ANALYZE TABLE for query optimization
- ✅ Connection pool sized appropriately
- ✅ Query timeout configured

### Application Level
- ✅ Enable batch operations
- ✅ Use pagination for large result sets
- ✅ Implement connection pool monitoring
- ✅ Configure appropriate transaction timeouts
- ✅ Use @Transactional(readOnly=true) for queries

### Caching Level
- ✅ Cache hit ratio > 80%
- ✅ TTL configured per cache region
- ✅ Cache eviction strategy in place
- ✅ Monitor cache memory usage

### Concurrency Level
- ✅ Distributed locks for critical sections
- ✅ Optimistic locking for high-read scenarios
- ✅ Pessimistic locking minimal and targeted
- ✅ Lock timeout configured
- ✅ Deadlock detection enabled

## Load Testing Results Template

```
=== Performance Test Results ===
Date: [DATE]
Duration: [DURATION]
Total Requests: [COUNT]
Successful: [COUNT] ([PERCENTAGE]%)
Failed: [COUNT] ([PERCENTAGE]%)

Response Times:
- Average: [MS]ms
- Median: [MS]ms
- 95th Percentile: [MS]ms
- 99th Percentile: [MS]ms
- Max: [MS]ms

Throughput: [TPS] transactions/second

Cache Statistics:
- Hit Ratio: [PERCENTAGE]%
- Miss Ratio: [PERCENTAGE]%

Database:
- Avg Query Time: [MS]ms
- Connection Pool Usage: [PERCENTAGE]%
- Deadlocks: [COUNT]
- Lock Wait Time: [MS]ms

Errors:
- Optimistic Lock Failures: [COUNT]
- Timeout Errors: [COUNT]
- Other Errors: [COUNT]

Recommendations:
[LIST RECOMMENDATIONS]
```

## Troubleshooting Performance Issues

### High Response Time
1. Check cache hit ratio
2. Review slow query log
3. Verify database indexes
4. Check connection pool exhaustion

### Lock Contention
1. Review lock acquisition time
2. Check for deadlocks
3. Verify lock ordering
4. Consider optimistic locking

### Memory Issues
1. Monitor JVM heap usage
2. Check Redis memory usage
3. Review cache TTL settings
4. Check for memory leaks

### Database Issues
1. Review connection pool metrics
2. Check for long-running transactions
3. Monitor table locks
4. Review query execution plans
