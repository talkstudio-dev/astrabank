# Quick Start Guide

Get the banking system running in 5 minutes!

## Prerequisites

- Java 17 or higher
- Docker & Docker Compose
- Maven 3.6+
- curl (for testing)

## Step 1: Start Infrastructure

```bash
# Start MySQL and Redis
docker-compose up -d

# Wait for services to be ready (about 30 seconds)
docker-compose ps
```

## Step 2: Verify Infrastructure

```bash
# Check MySQL
docker exec -it banking-mysql mysql -uroot -ppassword -e "SHOW DATABASES;"

# Check Redis
docker exec -it banking-redis redis-cli ping
```

## Step 3: Build and Run Application

```bash
# Build the application
mvn clean install -DskipTests

# Run the application
mvn spring-boot:run
```

The application will start on http://localhost:8080

## Step 4: Test the API

### Check Health
```bash
curl http://localhost:8080/api/v1/banking/health
```

### Get Account Details
```bash
curl http://localhost:8080/api/v1/banking/accounts/ACC0000001 | jq
```

Expected response:
```json
{
  "accountNumber": "ACC0000001",
  "accountType": "CHECKING",
  "balance": 10000.00,
  "currency": "USD",
  "status": "ACTIVE",
  "createdAt": "2024-01-01T00:00:00"
}
```

### Transfer Money
```bash
curl -X POST http://localhost:8080/api/v1/banking/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC0000001",
    "toAccountNumber": "ACC0000002",
    "amount": 100.00,
    "description": "Test transfer",
    "idempotencyKey": "test-001"
  }' | jq
```

Expected response:
```json
{
  "transactionReference": "TXN-1234567890-ABC123",
  "status": "COMPLETED",
  "fromAccountNumber": "ACC0000001",
  "toAccountNumber": "ACC0000002",
  "amount": 100.00,
  "completedAt": "2024-01-30T10:30:00"
}
```

### Verify Balance Updated
```bash
curl http://localhost:8080/api/v1/banking/accounts/ACC0000001/balance | jq
```

### Test Idempotency (Try same transfer again)
```bash
curl -X POST http://localhost:8080/api/v1/banking/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC0000001",
    "toAccountNumber": "ACC0000002",
    "amount": 100.00,
    "description": "Test transfer",
    "idempotencyKey": "test-001"
  }'
```

Expected: 409 Conflict - "Transaction already processed"

## Step 5: Verify Caching

```bash
# First call - hits database
time curl http://localhost:8080/api/v1/banking/accounts/ACC0000001

# Second call - hits cache (should be much faster)
time curl http://localhost:8080/api/v1/banking/accounts/ACC0000001
```

Check Redis cache:
```bash
docker exec -it banking-redis redis-cli
> KEYS banking:*
> GET banking:accounts::ACC0000001
```

## Step 6: Monitor the Application

### View Logs
```bash
# Application logs
tail -f logs/application.log

# Or if running with Maven
# Logs appear in console
```

### Check Actuator Endpoints
```bash
# Health check
curl http://localhost:8080/actuator/health | jq

# Metrics
curl http://localhost:8080/actuator/metrics | jq

# Cache statistics
curl http://localhost:8080/actuator/caches | jq
```

### View Redis Commander (GUI)
Open browser: http://localhost:8081

## Common Test Scenarios

### 1. Test Insufficient Funds
```bash
curl -X POST http://localhost:8080/api/v1/banking/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC0000001",
    "toAccountNumber": "ACC0000002",
    "amount": 999999.00,
    "description": "Should fail",
    "idempotencyKey": "test-insufficient"
  }'
```

Expected: 400 Bad Request - "Insufficient funds"

### 2. Test Invalid Account
```bash
curl http://localhost:8080/api/v1/banking/accounts/INVALID123
```

Expected: 404 Not Found - "Account not found"

### 3. Test Concurrent Transfers
```bash
# Run this script
for i in {1..10}; do
  curl -X POST http://localhost:8080/api/v1/banking/transfer \
    -H "Content-Type: application/json" \
    -d "{
      \"fromAccountNumber\": \"ACC0000001\",
      \"toAccountNumber\": \"ACC0000002\",
      \"amount\": 10.00,
      \"idempotencyKey\": \"concurrent-$i\"
    }" &
done
wait
```

### 4. Deposit Money
```bash
curl -X POST "http://localhost:8080/api/v1/banking/deposit?accountNumber=ACC0000003&amount=500.00&description=Salary" | jq
```

## Database Queries

Connect to MySQL:
```bash
docker exec -it banking-mysql mysql -uroot -ppassword banking_db
```

Useful queries:
```sql
-- View all accounts
SELECT * FROM accounts;

-- View recent transactions
SELECT * FROM transactions ORDER BY created_at DESC LIMIT 10;

-- Check transaction statistics
SELECT status, COUNT(*) FROM transactions GROUP BY status;

-- View account balances
SELECT account_number, balance FROM accounts;
```

## Troubleshooting

### Application won't start
```bash
# Check if ports are available
lsof -i :8080
lsof -i :3306
lsof -i :6379

# Check Docker containers
docker-compose ps
docker-compose logs
```

### Database connection failed
```bash
# Restart MySQL
docker-compose restart mysql

# Check MySQL logs
docker-compose logs mysql
```

### Redis connection failed
```bash
# Restart Redis
docker-compose restart redis

# Check Redis logs
docker-compose logs redis
```

### Cache not working
```bash
# Clear Redis cache
docker exec -it banking-redis redis-cli FLUSHALL

# Restart application
```

## Clean Up

```bash
# Stop application (Ctrl+C if running in terminal)

# Stop and remove Docker containers
docker-compose down

# Remove volumes (deletes all data)
docker-compose down -v
```

## Next Steps

1. **Read Documentation**:
   - [README.md](README.md) - Comprehensive overview
   - [ARCHITECTURE.md](ARCHITECTURE.md) - System architecture
   - [PERFORMANCE_TESTING.md](PERFORMANCE_TESTING.md) - Load testing

2. **Explore Code**:
   - Check `TransferService.java` for transaction logic
   - Review `Account.java` for entity design
   - Look at `RedisCacheConfig.java` for cache configuration

3. **Experiment**:
   - Modify cache TTL values
   - Add new endpoints
   - Implement new business logic
   - Try different isolation levels

4. **Performance Testing**:
   - Run concurrent transfer tests
   - Monitor database connections
   - Check cache hit ratios
   - Profile with JMeter

## Configuration Files Reference

- `pom.xml` - Maven dependencies
- `application.yml` - Spring Boot configuration
- `redisson.yaml` - Redisson configuration
- `schema.sql` - Database schema
- `docker-compose.yml` - Docker services

## Useful Commands Cheat Sheet

```bash
# Maven
mvn clean install          # Build project
mvn spring-boot:run       # Run application
mvn test                  # Run tests

# Docker
docker-compose up -d      # Start services
docker-compose down       # Stop services
docker-compose logs -f    # View logs
docker-compose ps         # List containers

# Redis
redis-cli                 # Connect to Redis
KEYS *                    # List all keys
FLUSHALL                  # Clear all data
INFO                      # Server info

# MySQL
mysql -h localhost -u root -p    # Connect
SHOW DATABASES;                   # List databases
USE banking_db;                   # Switch database
SHOW TABLES;                      # List tables
```

## Support

For issues or questions:
1. Check logs in console or logs directory
2. Review the documentation files
3. Verify Docker containers are running
4. Check database schema is loaded correctly

Happy coding! 🚀
