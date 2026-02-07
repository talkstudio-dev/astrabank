# Quick Start Guide - Banking Transfer Service

Get the application running in 10 minutes!

## Prerequisites Checklist

- [ ] Java 8 (JDK 1.8) installed
- [ ] Maven 3.x installed
- [ ] MySQL 5.x installed and running
- [ ] WildFly 8.x/9.x downloaded

## Step-by-Step Setup

### 1. Setup Database (2 minutes)

```bash
# Login to MySQL
mysql -u root -p

# Run the setup script
source database-setup.sql

# Exit MySQL
exit
```

**Verify:**
```bash
mysql -u bankuser -p banking_transfer_db -e "SELECT * FROM accounts;"
```

You should see 5 sample accounts with balances.

---

### 2. Setup WildFly (3 minutes)

```bash
# Set environment variable
export WILDFLY_HOME=/path/to/wildfly

# Configure MySQL driver module
mkdir -p $WILDFLY_HOME/modules/system/layers/base/com/mysql/main
cd $WILDFLY_HOME/modules/system/layers/base/com/mysql/main
wget https://repo1.maven.org/maven2/mysql/mysql-connector-java/5.1.47/mysql-connector-java-5.1.47.jar
```

**Create module.xml:**
```bash
cat > module.xml << 'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<module xmlns="urn:jboss:module:1.1" name="com.mysql">
    <resources>
        <resource-root path="mysql-connector-java-5.1.47.jar"/>
    </resources>
    <dependencies>
        <module name="javax.api"/>
        <module name="javax.transaction.api"/>
    </dependencies>
</module>
EOF
```

**Configure datasource in standalone.xml:**

Edit `$WILDFLY_HOME/standalone/configuration/standalone.xml`

Add inside `<datasources>`:
```xml
<datasource jndi-name="java:jboss/datasources/BankingTransferDS" 
            pool-name="BankingTransferDS" enabled="true">
    <connection-url>jdbc:mysql://localhost:3306/banking_transfer_db</connection-url>
    <driver>mysql</driver>
    <security>
        <user-name>bankuser</user-name>
        <password>bankpass123</password>
    </security>
</datasource>
```

Add inside `<drivers>`:
```xml
<driver name="mysql" module="com.mysql">
    <driver-class>com.mysql.jdbc.Driver</driver-class>
</driver>
```

**Setup JMS Queue:**
```bash
./wildfly-jms-setup.sh
```

---

### 3. Build Application (1 minute)

```bash
cd banking-transfer-service
mvn clean package
```

**Output:** `target/banking-transfer-service.war`

---

### 4. Deploy to WildFly (1 minute)

**Start WildFly:**
```bash
$WILDFLY_HOME/bin/standalone.sh
```

**Deploy application** (in new terminal):
```bash
cp target/banking-transfer-service.war $WILDFLY_HOME/standalone/deployments/
```

**Watch deployment:**
```bash
tail -f $WILDFLY_HOME/standalone/log/server.log
```

Look for: `Deployment "banking-transfer-service.war" deployed successfully`

---

### 5. Test the Application (3 minutes)

**Test 1: Health Check**
```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/health
```

Expected output:
```json
{"status":"UP","service":"Fund Transfer Service","timestamp":"..."}
```

**Test 2: Initiate Transfer**
```bash
curl -X POST http://localhost:8080/banking-transfer-service/rest/api/v1/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC1001",
    "toAccountNumber": "ACC1002",
    "amount": 100.00,
    "currency": "USD",
    "transferType": "INTERNAL",
    "description": "Test transfer",
    "initiatedBy": "admin"
  }'
```

Expected: HTTP 201 with transfer details and reference number

**Test 3: Verify Database**
```bash
mysql -u bankuser -p banking_transfer_db -e "
  SELECT account_number, balance FROM accounts 
  WHERE account_number IN ('ACC1001', 'ACC1002');
"
```

You should see:
- ACC1001: Balance decreased by 100
- ACC1002: Balance increased by 100

**Test 4: Check Transfer History**
```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/history/ACC1001?limit=5
```

Should show the transfer you just made.

**Test 5: Verify JMS Notifications**
```bash
grep "NotificationListener" $WILDFLY_HOME/standalone/log/server.log
```

Should show async email and SMS notifications being processed.

---

## Common Issues & Quick Fixes

### Issue: Port 8080 already in use
```bash
# Find and kill process
sudo lsof -i :8080
kill -9 <PID>
```

### Issue: MySQL connection failed
```bash
# Restart MySQL
sudo systemctl restart mysql

# Test connection
mysql -u bankuser -p banking_transfer_db
```

### Issue: Deployment failed
```bash
# Check error
cat $WILDFLY_HOME/standalone/deployments/banking-transfer-service.war.failed

# Redeploy
rm $WILDFLY_HOME/standalone/deployments/banking-transfer-service.war*
cp target/banking-transfer-service.war $WILDFLY_HOME/standalone/deployments/
```

---

## Using Postman

1. Import collection: `Banking-Transfer-Service-API.postman_collection.json`
2. Set variable `baseUrl` to: `http://localhost:8080/banking-transfer-service/rest/api/v1`
3. Run requests in order:
   - Health Check
   - Initiate Transfer - Internal
   - Get Transfer by Reference (use reference from step 2)
   - Get Transfer History

---

## IDE Setup (Optional)

**IntelliJ IDEA:**
1. Import as Maven project
2. Set JDK to 1.8
3. Configure WildFly server
4. Deploy and debug

**Eclipse:**
1. Import as Existing Maven Project
2. Add WildFly Runtime
3. Add project to server
4. Run on Server

---

## Next Steps

1. **Read Documentation:**
   - `README.md` - Complete overview
   - `API-DOCUMENTATION.md` - API reference
   - `DEPLOYMENT-GUIDE.md` - Detailed deployment

2. **Explore Code:**
   - `src/main/java/com/bankenterprise/transfer/` - Java source
   - `src/main/resources/applicationContext.xml` - Spring config
   - `src/main/webapp/WEB-INF/web.xml` - Servlet config

3. **Test More Scenarios:**
   - Insufficient funds
   - Invalid account numbers
   - Different transfer types
   - Concurrent transfers

4. **Monitor Logs:**
   - Application: `$WILDFLY_HOME/standalone/log/server.log`
   - Hibernate SQL: Look for "Hibernate:"
   - JMS messages: Look for "NotificationListener"

---

## Support

For issues or questions:
- Check `DEPLOYMENT-GUIDE.md` troubleshooting section
- Review WildFly logs
- Verify database connection
- Ensure all dependencies are correct

---

**You're all set! Start transferring funds! 🚀**
