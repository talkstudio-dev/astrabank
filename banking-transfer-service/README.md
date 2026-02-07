# Banking Transfer Service

Enterprise-grade fund transfer backend service built with **Spring Framework 4.0**, **RESTEasy 2.3.x**, **Hibernate 4.2.x**, and **JMS** for asynchronous messaging.

## Architecture Overview

This is a real-world banking application that demonstrates:

- **RESTful API** using JAX-RS (RESTEasy 2.3.x)
- **Transaction Management** with Spring TX
- **ORM** with Hibernate 4.2.x and Spring ORM
- **Async Messaging** with Spring JMS and WildFly HornetQ/ActiveMQ
- **Dependency Injection** using Spring Core (XML-based configuration)
- **Database** MySQL 5.x with connection pooling
- **Application Server** WildFly 8.x/9.x deployment

## Technology Stack

| Component | Technology | Version |
|-----------|-----------|---------|
| Java | JDK | 1.8 |
| Spring Framework | Core, Web, ORM, JMS, TX | 4.0.9.RELEASE |
| JAX-RS Implementation | RESTEasy | 2.3.10.Final |
| ORM | Hibernate | 4.2.21.Final |
| Database | MySQL | 5.x |
| Application Server | WildFly | 8.x/9.x |
| Build Tool | Maven | 3.x |
| Messaging | JMS (HornetQ/ActiveMQ) | Built-in WildFly |

## Features

### 1. Fund Transfer Operations
- **Initiate Transfer**: Transfer funds between accounts
- **Transaction Management**: ACID-compliant with optimistic locking
- **Concurrent Control**: Prevents race conditions using database versioning
- **Transfer History**: Query historical transactions

### 2. Asynchronous Notifications (JMS)
- **Email Notifications**: Async email alerts via JMS queue
- **SMS Notifications**: Async SMS alerts via JMS queue
- **Message Producer**: Sends transfer notifications to JMS queue
- **Message Consumer**: Processes notifications asynchronously
- **Scalability**: Configurable concurrent consumers (3-10)

### 3. REST API Endpoints

#### Initiate Transfer
```
POST /rest/api/v1/transfers
Content-Type: application/json

{
  "fromAccountNumber": "ACC1001",
  "toAccountNumber": "ACC1002",
  "amount": 1000.00,
  "currency": "USD",
  "transferType": "INTERNAL",
  "description": "Monthly payment",
  "initiatedBy": "john.doe"
}
```

#### Get Transfer by Reference
```
GET /rest/api/v1/transfers/{referenceNumber}
```

#### Get Transfer History
```
GET /rest/api/v1/transfers/history/{accountNumber}?limit=10
```

#### Get Pending Transfers
```
GET /rest/api/v1/transfers/pending
```

#### Health Check
```
GET /rest/api/v1/transfers/health
```

## Project Structure

```
banking-transfer-service/
├── pom.xml
├── database-setup.sql
├── wildfly-jms-setup.sh
└── src/
    └── main/
        ├── java/
        │   └── com/bankenterprise/transfer/
        │       ├── domain/           # JPA Entities
        │       │   ├── Account.java
        │       │   ├── FundTransfer.java
        │       │   ├── AccountType.java
        │       │   ├── AccountStatus.java
        │       │   ├── TransferType.java
        │       │   └── TransferStatus.java
        │       ├── repository/       # Hibernate DAOs
        │       │   ├── AccountRepository.java
        │       │   └── FundTransferRepository.java
        │       ├── service/          # Business Logic
        │       │   └── FundTransferService.java
        │       ├── rest/             # JAX-RS Resources
        │       │   └── TransferResource.java
        │       ├── jms/              # JMS Components
        │       │   ├── TransferNotificationProducer.java
        │       │   └── TransferNotificationListener.java
        │       ├── dto/              # Data Transfer Objects
        │       │   ├── TransferRequest.java
        │       │   ├── TransferResponse.java
        │       │   └── NotificationMessage.java
        │       └── exception/        # Custom Exceptions
        │           ├── AccountNotFoundException.java
        │           ├── InsufficientFundsException.java
        │           └── TransferException.java
        ├── resources/
        │   ├── applicationContext.xml  # Spring XML Config
        │   ├── application.properties  # DB Properties
        │   └── logback.xml            # Logging Config
        └── webapp/
            └── WEB-INF/
                ├── web.xml                        # Servlet 3.0 Config
                └── jboss-deployment-structure.xml # WildFly modules
```

## Prerequisites

1. **Java Development Kit (JDK) 1.8**
   ```bash
   java -version
   ```

2. **Apache Maven 3.x**
   ```bash
   mvn -version
   ```

3. **MySQL 5.x**
   ```bash
   mysql --version
   ```

4. **WildFly 8.x or 9.x**
   - Download from: https://www.wildfly.org/downloads/

## Setup Instructions

### 1. Database Setup

```bash
# Start MySQL server
sudo systemctl start mysql

# Run database setup script
mysql -u root -p < database-setup.sql

# Verify database creation
mysql -u bankuser -p banking_transfer_db
```

### 2. WildFly Configuration

#### Install WildFly
```bash
cd /opt
wget https://download.jboss.org/wildfly/9.0.2.Final/wildfly-9.0.2.Final.tar.gz
tar -xzf wildfly-9.0.2.Final.tar.gz
ln -s wildfly-9.0.2.Final wildfly
export WILDFLY_HOME=/opt/wildfly
```

#### Configure JMS Queue
```bash
# Start WildFly
$WILDFLY_HOME/bin/standalone.sh

# In another terminal, run JMS setup
./wildfly-jms-setup.sh
```

#### Configure MySQL Datasource (Manual)

Edit `$WILDFLY_HOME/standalone/configuration/standalone.xml`:

```xml
<datasources>
    <datasource jndi-name="java:jboss/datasources/BankingTransferDS" 
                pool-name="BankingTransferDS" 
                enabled="true">
        <connection-url>jdbc:mysql://localhost:3306/banking_transfer_db</connection-url>
        <driver>mysql</driver>
        <security>
            <user-name>bankuser</user-name>
            <password>bankpass123</password>
        </security>
    </datasource>
    <drivers>
        <driver name="mysql" module="com.mysql">
            <driver-class>com.mysql.jdbc.Driver</driver-class>
        </driver>
    </drivers>
</datasources>
```

### 3. Build the Application

```bash
# Clean and build
mvn clean package

# This creates: target/banking-transfer-service.war
```

### 4. Deploy to WildFly

#### Option 1: Hot Deploy
```bash
cp target/banking-transfer-service.war $WILDFLY_HOME/standalone/deployments/
```

#### Option 2: Admin Console
1. Access: http://localhost:9990/console
2. Navigate to: Deployments
3. Add deployment: Upload WAR file

#### Option 3: CLI Deploy
```bash
$WILDFLY_HOME/bin/jboss-cli.sh --connect
deploy target/banking-transfer-service.war
```

### 5. Verify Deployment

```bash
# Check deployment status
tail -f $WILDFLY_HOME/standalone/log/server.log

# Test health endpoint
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/health
```

## Usage Examples

### 1. Initiate Transfer

```bash
curl -X POST http://localhost:8080/banking-transfer-service/rest/api/v1/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC1001",
    "toAccountNumber": "ACC1002",
    "amount": 500.00,
    "currency": "USD",
    "transferType": "INTERNAL",
    "description": "Payment for services",
    "initiatedBy": "john.doe"
  }'
```

**Response:**
```json
{
  "transferId": 1,
  "referenceNumber": "TXN1706912345ABC123DE",
  "fromAccountNumber": "ACC1001",
  "toAccountNumber": "ACC1002",
  "amount": 500.00,
  "currency": "USD",
  "transferType": "INTERNAL",
  "status": "COMPLETED",
  "description": "Payment for services",
  "initiatedBy": "john.doe",
  "createdAt": "2024-02-03T10:30:45.123",
  "completedAt": "2024-02-03T10:30:45.567"
}
```

### 2. Get Transfer Status

```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/TXN1706912345ABC123DE
```

### 3. Get Transfer History

```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/history/ACC1001?limit=5
```

### 4. Monitor JMS Queue

Check WildFly logs for async notification processing:

```bash
tail -f $WILDFLY_HOME/standalone/log/server.log | grep "NotificationListener"
```

## Transaction Flow

1. **Request Received**: REST endpoint receives transfer request
2. **Validation**: Validates accounts and balance
3. **Transaction Start**: Spring @Transactional begins
4. **Debit Account**: Subtract from source with optimistic locking
5. **Credit Account**: Add to destination with optimistic locking
6. **Save Transfer**: Record transaction in database
7. **Commit**: Spring commits transaction
8. **JMS Send**: Async notification sent to queue
9. **Response**: Return transfer details to client
10. **JMS Process**: Background listener processes notifications

## Spring Configuration Highlights

### Transaction Management
```xml
<tx:annotation-driven transaction-manager="transactionManager"/>

<bean id="transactionManager" 
      class="org.springframework.orm.hibernate4.HibernateTransactionManager">
    <property name="sessionFactory" ref="sessionFactory"/>
</bean>
```

### Hibernate SessionFactory
```xml
<bean id="sessionFactory" 
      class="org.springframework.orm.hibernate4.LocalSessionFactoryBean">
    <property name="dataSource" ref="dataSource"/>
    <property name="packagesToScan" value="com.bankenterprise.transfer.domain"/>
    <property name="hibernateProperties">...</property>
</bean>
```

### JMS Configuration
```xml
<bean id="jmsTemplate" class="org.springframework.jms.core.JmsTemplate">
    <property name="connectionFactory" ref="connectionFactory"/>
    <property name="sessionTransacted" value="true"/>
</bean>

<jms:listener-container connection-factory="connectionFactory" concurrency="3-10">
    <jms:listener destination="java:/jms/queue/TransferNotificationQueue"
                  ref="transferNotificationListener"/>
</jms:listener-container>
```

## Database Schema

### Accounts Table
- `id`: Primary key
- `account_number`: Unique account identifier
- `customer_id`: Customer reference
- `balance`: Account balance (DECIMAL 15,2)
- `version`: Optimistic locking version

### Fund Transfers Table
- `id`: Primary key
- `reference_number`: Unique transaction reference
- `from_account_id`: Source account FK
- `to_account_id`: Destination account FK
- `amount`: Transfer amount
- `status`: PENDING, IN_PROGRESS, COMPLETED, FAILED
- `version`: Optimistic locking version

## Concurrency Control

The application uses **optimistic locking** with Hibernate `@Version`:

```java
@Version
@Column(name = "version")
private Integer version;
```

This prevents:
- Lost updates
- Concurrent balance modifications
- Race conditions

## Error Handling

| Error | HTTP Status | Description |
|-------|------------|-------------|
| AccountNotFoundException | 404 | Account not found |
| InsufficientFundsException | 400 | Insufficient balance |
| TransferException | 400 | Business validation failed |
| Internal errors | 500 | Unexpected server errors |

## Logging

Logs are written to:
- Console: Standard output
- File: `$WILDFLY_HOME/standalone/log/banking-transfer-service.log`

Log levels:
- Application: DEBUG
- Spring: INFO
- Hibernate: DEBUG (SQL queries)
- JMS: DEBUG

## Testing

### Manual Testing

1. Check account balances:
```sql
SELECT account_number, balance FROM accounts;
```

2. Initiate transfer via API

3. Verify balances updated:
```sql
SELECT account_number, balance FROM accounts;
```

4. Check transfer record:
```sql
SELECT * FROM fund_transfers ORDER BY created_at DESC LIMIT 1;
```

5. Monitor JMS logs for notifications

## Production Considerations

1. **Security**: Add authentication/authorization (Spring Security)
2. **Rate Limiting**: Implement API rate limiting
3. **Audit Trail**: Enhanced logging for compliance
4. **Monitoring**: JMX, Prometheus metrics
5. **High Availability**: Clustered WildFly deployment
6. **Database**: Master-slave replication
7. **JMS**: Persistent messages, dead letter queue
8. **Error Recovery**: Retry mechanisms, circuit breakers

## Troubleshooting

### Issue: Transaction rollback
**Solution**: Check Hibernate logs, verify optimistic locking

### Issue: JMS messages not consumed
**Solution**: 
- Verify queue exists: `wildfly-jms-setup.sh`
- Check WildFly messaging subsystem
- Verify JNDI names match

### Issue: Connection pool exhausted
**Solution**: Adjust `db.maxTotal` in `application.properties`

## License

Enterprise Banking Application - Internal Use Only

## Contact

For support, contact: architecture@bankenterprise.com

---

**Built with Spring Framework 4.0 | RESTEasy 2.3 | Hibernate 4.2 | JMS**
