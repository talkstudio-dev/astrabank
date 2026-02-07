# Deployment Guide - Banking Transfer Service

Complete step-by-step deployment guide for WildFly Application Server.

## Table of Contents
1. [Environment Setup](#environment-setup)
2. [Database Configuration](#database-configuration)
3. [WildFly Installation](#wildfly-installation)
4. [Application Deployment](#application-deployment)
5. [Verification](#verification)
6. [Troubleshooting](#troubleshooting)

---

## Environment Setup

### 1. Install Java 8 (JDK 1.8)

**Linux/Mac:**
```bash
# Check current version
java -version

# Install OpenJDK 8
sudo apt-get update
sudo apt-get install openjdk-8-jdk

# Set JAVA_HOME
export JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
export PATH=$JAVA_HOME/bin:$PATH

# Verify
java -version
javac -version
```

**Windows:**
1. Download JDK 8 from Oracle
2. Install to `C:\Program Files\Java\jdk1.8.0_xxx`
3. Set environment variables:
   - `JAVA_HOME`: `C:\Program Files\Java\jdk1.8.0_xxx`
   - Add to `PATH`: `%JAVA_HOME%\bin`

### 2. Install Maven

**Linux/Mac:**
```bash
wget https://archive.apache.org/dist/maven/maven-3/3.6.3/binaries/apache-maven-3.6.3-bin.tar.gz
tar -xzf apache-maven-3.6.3-bin.tar.gz
sudo mv apache-maven-3.6.3 /opt/maven
export M2_HOME=/opt/maven
export PATH=$M2_HOME/bin:$PATH

# Verify
mvn -version
```

---

## Database Configuration

### 1. Install MySQL 5.x

**Linux:**
```bash
sudo apt-get update
sudo apt-get install mysql-server-5.7

# Start MySQL
sudo systemctl start mysql
sudo systemctl enable mysql

# Secure installation
sudo mysql_secure_installation
```

### 2. Create Database and User

```bash
# Login as root
mysql -u root -p

# Run setup script
source database-setup.sql

# Or manually:
CREATE DATABASE banking_transfer_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'bankuser'@'localhost' IDENTIFIED BY 'bankpass123';
GRANT ALL PRIVILEGES ON banking_transfer_db.* TO 'bankuser'@'localhost';
FLUSH PRIVILEGES;
```

### 3. Verify Database Setup

```bash
mysql -u bankuser -p banking_transfer_db

# Check tables (created by Hibernate on first run)
SHOW TABLES;

# View sample data
SELECT * FROM accounts;
```

---

## WildFly Installation

### 1. Download WildFly 9.0.2

```bash
cd /opt
sudo wget https://download.jboss.org/wildfly/9.0.2.Final/wildfly-9.0.2.Final.tar.gz
sudo tar -xzf wildfly-9.0.2.Final.tar.gz
sudo ln -s wildfly-9.0.2.Final wildfly
sudo chown -R $USER:$USER wildfly-9.0.2.Final

# Set environment variable
export WILDFLY_HOME=/opt/wildfly
echo "export WILDFLY_HOME=/opt/wildfly" >> ~/.bashrc
```

### 2. Configure MySQL Driver Module

**Create module directory:**
```bash
mkdir -p $WILDFLY_HOME/modules/system/layers/base/com/mysql/main
```

**Download MySQL Connector:**
```bash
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

### 3. Configure Datasource in standalone.xml

**Edit configuration:**
```bash
vi $WILDFLY_HOME/standalone/configuration/standalone.xml
```

**Add datasource** (inside `<datasources>` tag):
```xml
<datasource jndi-name="java:jboss/datasources/BankingTransferDS" 
            pool-name="BankingTransferDS" 
            enabled="true" 
            use-java-context="true">
    <connection-url>jdbc:mysql://localhost:3306/banking_transfer_db?useSSL=false</connection-url>
    <driver>mysql</driver>
    <security>
        <user-name>bankuser</user-name>
        <password>bankpass123</password>
    </security>
    <validation>
        <validate-on-match>true</validate-on-match>
        <background-validation>false</background-validation>
    </validation>
    <statement>
        <prepared-statement-cache-size>32</prepared-statement-cache-size>
    </statement>
</datasource>
```

**Add driver** (inside `<drivers>` tag):
```xml
<driver name="mysql" module="com.mysql">
    <driver-class>com.mysql.jdbc.Driver</driver-class>
</driver>
```

### 4. Configure JMS Queue

**Option A: Using CLI Script**
```bash
./wildfly-jms-setup.sh
```

**Option B: Manual Configuration**

Edit `standalone.xml` and add inside `<subsystem xmlns="urn:jboss:domain:messaging:2.0">`:

```xml
<jms-queue name="TransferNotificationQueue">
    <entry name="java:/jms/queue/TransferNotificationQueue"/>
    <entry name="java:jboss/exported/jms/queue/TransferNotificationQueue"/>
</jms-queue>
```

### 5. Add Management User (Optional)

```bash
$WILDFLY_HOME/bin/add-user.sh

# Follow prompts:
# Type: Management User (a)
# Username: admin
# Password: admin123
```

### 6. Start WildFly

```bash
$WILDFLY_HOME/bin/standalone.sh

# Or start in background:
nohup $WILDFLY_HOME/bin/standalone.sh > /dev/null 2>&1 &

# Check logs:
tail -f $WILDFLY_HOME/standalone/log/server.log
```

**Access Admin Console:**
http://localhost:9990/console

---

## Application Deployment

### 1. Build Application

```bash
cd banking-transfer-service

# Clean build
mvn clean package

# This creates: target/banking-transfer-service.war
```

**Build output should show:**
```
[INFO] Building war: /path/to/target/banking-transfer-service.war
[INFO] BUILD SUCCESS
```

### 2. Deploy to WildFly

**Method 1: Hot Deploy (Recommended)**
```bash
cp target/banking-transfer-service.war $WILDFLY_HOME/standalone/deployments/

# Wait for deployment marker
ls -la $WILDFLY_HOME/standalone/deployments/banking-transfer-service.war.deployed
```

**Method 2: CLI Deploy**
```bash
$WILDFLY_HOME/bin/jboss-cli.sh --connect

# In CLI:
deploy /path/to/banking-transfer-service/target/banking-transfer-service.war

# Verify:
deployment-info

# Exit:
exit
```

**Method 3: Admin Console**
1. Navigate to: http://localhost:9990/console
2. Go to: **Deployments** → **Add**
3. Upload: `banking-transfer-service.war`
4. Enable deployment

### 3. Monitor Deployment

```bash
# Watch server logs
tail -f $WILDFLY_HOME/standalone/log/server.log

# Look for successful deployment:
# "JBAS015876: Starting deployment of "banking-transfer-service.war""
# "JBAS015965: Deployment "banking-transfer-service.war" deployed successfully"
```

---

## Verification

### 1. Check Deployment Status

```bash
# Via CLI
$WILDFLY_HOME/bin/jboss-cli.sh --connect --command="deployment-info"

# Via curl
curl http://localhost:9990/management
```

### 2. Test Welcome Page

```bash
curl http://localhost:8080/banking-transfer-service/

# Should return HTML welcome page
```

### 3. Test Health Endpoint

```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/health

# Expected response:
{
  "status": "UP",
  "service": "Fund Transfer Service",
  "timestamp": "..."
}
```

### 4. Test Fund Transfer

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

# Expected: 201 Created with transfer details
```

### 5. Verify Database Changes

```bash
mysql -u bankuser -p banking_transfer_db

# Check updated balances
SELECT account_number, balance FROM accounts WHERE account_number IN ('ACC1001', 'ACC1002');

# Check transfer record
SELECT * FROM fund_transfers ORDER BY created_at DESC LIMIT 1;
```

### 6. Verify JMS Notifications

```bash
# Check logs for async notification processing
grep "NotificationListener" $WILDFLY_HOME/standalone/log/server.log

# Should show:
# "Received notification message"
# "Processing EMAIL notification"
# "Sending EMAIL to: ..."
```

---

## Troubleshooting

### Issue 1: Deployment Failed

**Symptom:** WAR not deploying, `.failed` marker present

**Solution:**
```bash
# Check deployment error
cat $WILDFLY_HOME/standalone/deployments/banking-transfer-service.war.failed

# Check server logs
tail -100 $WILDFLY_HOME/standalone/log/server.log

# Common fixes:
# - Verify JAVA_HOME points to JDK 8
# - Ensure MySQL is running
# - Check datasource configuration
# - Verify JMS queue exists
```

### Issue 2: Database Connection Failed

**Symptom:** Exception: "Cannot create PoolableConnectionFactory"

**Solution:**
```bash
# Test MySQL connection
mysql -u bankuser -p -h localhost banking_transfer_db

# Verify datasource in standalone.xml
# Check MySQL is running:
sudo systemctl status mysql

# Verify credentials in standalone.xml match database
```

### Issue 3: JMS Queue Not Found

**Symptom:** "Destination not found: TransferNotificationQueue"

**Solution:**
```bash
# Run JMS setup script
./wildfly-jms-setup.sh

# Or verify in standalone.xml:
grep -A 5 "TransferNotificationQueue" $WILDFLY_HOME/standalone/configuration/standalone.xml

# Restart WildFly after changes
```

### Issue 4: Port Already in Use

**Symptom:** "Address already in use: 8080"

**Solution:**
```bash
# Find process using port 8080
sudo lsof -i :8080
# or
sudo netstat -tulpn | grep 8080

# Kill the process
kill -9 <PID>

# Or change WildFly port in standalone.xml:
# <socket-binding name="http" port="${jboss.http.port:8080}"/>
# Change to: port="${jboss.http.port:8081}"
```

### Issue 5: 404 Not Found on API Calls

**Symptom:** API endpoints return 404

**Solution:**
```bash
# Verify deployment name matches URL
# URL should be: /banking-transfer-service/rest/api/v1/transfers
# If WAR is renamed, URL changes

# Check RESTEasy resources loaded:
grep "resteasy" $WILDFLY_HOME/standalone/log/server.log

# Verify web.xml servlet mapping
cat src/main/webapp/WEB-INF/web.xml | grep servlet-mapping
```

### Issue 6: Hibernate Schema Not Created

**Symptom:** Tables not appearing in database

**Solution:**
```bash
# Check application.properties:
hibernate.hbm2ddl.auto=update  # Should be 'update' or 'create'

# Check Hibernate logs:
grep "schema" $WILDFLY_HOME/standalone/log/server.log

# Manually create tables if needed:
# See CREATE TABLE statements in database-setup.sql
```

### Issue 7: Transaction Rollback

**Symptom:** Transfers failing, balance not updated

**Solution:**
```bash
# Check transaction logs:
grep "transaction" $WILDFLY_HOME/standalone/log/server.log

# Verify optimistic locking version columns exist
# Check for concurrent modification exceptions
# Review transfer_service.log for specific errors
```

---

## Performance Tuning

### Database Connection Pool

Edit `application.properties`:
```properties
db.initialSize=10
db.maxTotal=50
db.maxIdle=20
db.minIdle=10
```

### JMS Concurrency

Edit `applicationContext.xml`:
```xml
<jms:listener-container concurrency="5-15">
```

### Hibernate Batch Size

Edit `applicationContext.xml`:
```xml
<prop key="hibernate.jdbc.batch_size">50</prop>
```

---

## Production Checklist

- [ ] Change default passwords (database, admin console)
- [ ] Enable SSL/TLS
- [ ] Configure firewall rules
- [ ] Set up monitoring (JMX, metrics)
- [ ] Configure log rotation
- [ ] Set up database backups
- [ ] Implement authentication/authorization
- [ ] Configure clustering (if needed)
- [ ] Set up health checks/alerts
- [ ] Review and harden security settings

---

## Quick Reference

**Start WildFly:**
```bash
$WILDFLY_HOME/bin/standalone.sh
```

**Stop WildFly:**
```bash
$WILDFLY_HOME/bin/jboss-cli.sh --connect --command=:shutdown
```

**Redeploy Application:**
```bash
cp target/banking-transfer-service.war $WILDFLY_HOME/standalone/deployments/
touch $WILDFLY_HOME/standalone/deployments/banking-transfer-service.war.dodeploy
```

**View Logs:**
```bash
tail -f $WILDFLY_HOME/standalone/log/server.log
```

**Check JMS Queue:**
```bash
$WILDFLY_HOME/bin/jboss-cli.sh --connect
/subsystem=messaging/hornetq-server=default/jms-queue=TransferNotificationQueue:read-resource(include-runtime=true)
```

---

**Deployment Complete!** 

Your Banking Transfer Service is now running at:
- Application: http://localhost:8080/banking-transfer-service/
- REST API: http://localhost:8080/banking-transfer-service/rest/api/v1/transfers
- Admin Console: http://localhost:9990/console
