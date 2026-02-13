# Quick Start Guide

Get the Enterprise File Processing System up and running in 5 minutes!

## Prerequisites Check

Before starting, ensure you have:
- ✅ Java 17 or higher (`java -version`)
- ✅ Maven 3.6+ (`mvn -version`)
- ✅ Docker & Docker Compose (optional but recommended)

## Option 1: Docker Compose (Recommended - Fastest)

### Step 1: Start All Services

```bash
# Clone/navigate to project directory
cd file-processing-app

# Start everything with one command
docker-compose up -d

# Check logs
docker-compose logs -f app
```

That's it! The application will be running at `http://localhost:8080/api`

### Step 2: Verify Services

```bash
# Check all containers are running
docker-compose ps

# Should show:
# - postgres (running)
# - activemq (running)
# - app (running)
```

### Access Points
- **Application API**: http://localhost:8080/api
- **ActiveMQ Console**: http://localhost:8161/admin (admin/admin)
- **PostgreSQL**: localhost:5432 (dbuser/dbpass)

### Step 3: Test the API

```bash
# Upload a sample file
curl -X POST http://localhost:8080/api/files/upload \
  -F "file=@sample_customers.csv" \
  -F "fileType=CSV" \
  -F "username=testuser"

# Response:
# {
#   "success": true,
#   "jobId": 1,
#   "status": "QUEUED"
# }

# Check job status
curl http://localhost:8080/api/files/jobs/1
```

## Option 2: Manual Setup

### Step 1: Setup PostgreSQL

```bash
# Create database
createdb fileprocessing

# Run schema
psql -d fileprocessing -f schema.sql
```

### Step 2: Setup ActiveMQ

```bash
# Download ActiveMQ
wget https://archive.apache.org/dist/activemq/5.16.6/apache-activemq-5.16.6-bin.tar.gz
tar -xzf apache-activemq-5.16.6-bin.tar.gz
cd apache-activemq-5.16.6

# Start ActiveMQ
bin/activemq start
```

### Step 3: Configure Application

Edit `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/fileprocessing
    username: YOUR_DB_USER
    password: YOUR_DB_PASSWORD
  
  activemq:
    broker-url: tcp://localhost:61616
```

### Step 4: Build and Run

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run

# Or run the JAR
java -jar target/file-processing-1.0.0.jar
```

## Quick Test Scenarios

### Scenario 1: Import Customer Data

```bash
# 1. Upload CSV file
curl -X POST http://localhost:8080/api/files/upload \
  -F "file=@sample_customers.csv" \
  -F "fileType=CSV" \
  -F "username=john"

# Note the jobId from response

# 2. Monitor progress
curl http://localhost:8080/api/files/jobs/1

# 3. Once completed, verify data
# Connect to database and check customers table
```

### Scenario 2: Export Customer Data

```bash
# 1. Request export
curl -X POST "http://localhost:8080/api/files/export?fileType=CSV&username=john"

# Response will include jobId

# 2. Check export status
curl http://localhost:8080/api/files/jobs/2

# 3. Download file when status is COMPLETED
curl -O http://localhost:8080/api/files/download/2
```

### Scenario 3: Trigger Scheduled Export

```bash
# Trigger immediate export (without waiting for scheduled time)
curl -X POST http://localhost:8080/api/files/schedule/export-now

# Check job was created
curl "http://localhost:8080/api/files/jobs/status/QUEUED"
```

## Common Commands

### Docker Compose Management

```bash
# Start services
docker-compose up -d

# Stop services
docker-compose down

# View logs
docker-compose logs -f app

# Restart specific service
docker-compose restart app

# Clean everything (including volumes)
docker-compose down -v
```

### Database Queries

```bash
# Connect to database
docker exec -it fileprocessing-db psql -U dbuser -d fileprocessing

# Check recent jobs
SELECT id, file_name, status, processed_records, total_records 
FROM file_processing_jobs 
ORDER BY created_at DESC 
LIMIT 10;

# Check customer count
SELECT COUNT(*) FROM customers;

# Exit
\q
```

### ActiveMQ Monitoring

Open browser: http://localhost:8161/admin

- Username: `admin`
- Password: `admin`

Navigate to "Queues" to see:
- `file.processing.queue`
- Number of pending messages
- Messages enqueued/dequeued

## Troubleshooting

### Problem: Port Already in Use

```bash
# Check what's using port 8080
lsof -i :8080

# Kill the process or change app port in application.yml
server:
  port: 8081
```

### Problem: Database Connection Failed

```bash
# Verify PostgreSQL is running
docker-compose ps postgres

# Check logs
docker-compose logs postgres

# Restart PostgreSQL
docker-compose restart postgres
```

### Problem: ActiveMQ Not Reachable

```bash
# Check ActiveMQ container
docker-compose ps activemq

# View ActiveMQ logs
docker-compose logs activemq

# Restart ActiveMQ
docker-compose restart activemq
```

### Problem: File Upload Fails

Check:
1. File size < 100MB (configurable in application.yml)
2. File extension matches fileType parameter
3. Upload directory exists and has write permissions

```bash
# Create directories if needed
mkdir -p uploads exports archive
chmod 755 uploads exports archive
```

## Testing with Postman

1. Import the collection: `FileProcessing_Postman_Collection.json`
2. Update variables if needed:
   - `baseUrl`: http://localhost:8080/api
   - `username`: your test username
3. Run requests in order:
   - Upload File
   - Get Job Status
   - Request Export
   - Download File

## Monitoring Application Health

```bash
# Check application health
curl http://localhost:8080/api/actuator/health

# View metrics
curl http://localhost:8080/api/actuator/metrics

# Check scheduled tasks
curl http://localhost:8080/api/actuator/scheduledtasks
```

## Next Steps

1. **Review Logs**: Check `logs/file-processing.log` for detailed information
2. **Explore API**: Use Postman collection for all endpoints
3. **Monitor Jobs**: Access database to see job history
4. **Customize**: Modify `application.yml` for your environment
5. **Scale**: Add more consumer instances for higher throughput

## Production Checklist

Before deploying to production:

- [ ] Change default passwords (database, ActiveMQ)
- [ ] Configure proper logging (log aggregation)
- [ ] Set up monitoring and alerts
- [ ] Configure SSL/TLS for all connections
- [ ] Implement authentication and authorization
- [ ] Set up database backups
- [ ] Configure file storage (NAS, S3, etc.)
- [ ] Set up load balancer for multiple app instances
- [ ] Configure ActiveMQ clustering
- [ ] Review and adjust resource limits

## Support

For issues:
1. Check application logs: `logs/file-processing.log`
2. Check Docker logs: `docker-compose logs`
3. Verify all services are running: `docker-compose ps`
4. Review this guide and README.md

---

**Congratulations!** 🎉 Your file processing system is now ready to use!
