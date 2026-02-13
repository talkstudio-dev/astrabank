# Enterprise File Processing System

A production-ready Spring Boot application for asynchronous file import/export with JMS (ActiveMQ) and batch processing using Quartz Scheduler.

## 🚀 Features

### Core Functionality
- **Asynchronous File Processing**: Upload files and process them asynchronously using JMS message queues
- **Import Support**: CSV and Excel file imports with validation and batch processing
- **Export Support**: Generate CSV/Excel exports of customer data
- **Batch Scheduling**: Automated daily exports and file cleanup using Quartz Scheduler
- **Job Tracking**: Track processing status, progress, and errors
- **File Management**: Automatic archival and cleanup of old processed files

### Technical Features
- Spring Boot 3.2.2 with Java 17
- JMS with ActiveMQ for asynchronous message processing
- Quartz Scheduler for batch job scheduling
- PostgreSQL database with JPA/Hibernate
- RESTful API endpoints
- Chunked processing for large files
- Transaction management
- Comprehensive error handling and logging

## 📋 Prerequisites

- Java 17 or higher
- Maven 3.6+
- PostgreSQL 12+
- Apache ActiveMQ 5.16+
- Docker (optional, for containerized deployment)

## 🛠️ Installation & Setup

### 1. Database Setup

```bash
# Create database
createdb fileprocessing

# Run schema
psql -d fileprocessing -f schema.sql
```

### 2. ActiveMQ Setup

```bash
# Download and extract ActiveMQ
wget https://archive.apache.org/dist/activemq/5.16.6/apache-activemq-5.16.6-bin.tar.gz
tar -xzf apache-activemq-5.16.6-bin.tar.gz
cd apache-activemq-5.16.6

# Start ActiveMQ
bin/activemq start
```

ActiveMQ Console: http://localhost:8161/admin (admin/admin)

### 3. Application Configuration

Update `application.yml` with your database and ActiveMQ credentials:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/fileprocessing
    username: your_db_user
    password: your_db_password
  
  activemq:
    broker-url: tcp://localhost:61616
    user: admin
    password: admin
```

### 4. Build & Run

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run

# Or run the JAR
java -jar target/file-processing-1.0.0.jar
```

Application will start on: http://localhost:8080/api

## 📁 Project Structure

```
src/main/java/com/enterprise/fileprocessing/
├── config/
│   ├── AutowiringSpringBeanJobFactory.java
│   ├── JmsConfig.java
│   └── QuartzConfig.java
├── controller/
│   └── FileProcessingController.java
├── domain/
│   ├── Customer.java
│   └── FileProcessingJob.java
├── dto/
│   ├── CustomerDTO.java
│   └── FileProcessingMessage.java
├── job/
│   ├── DailyCustomerExportJob.java
│   └── FileCleanupJob.java
├── repository/
│   ├── CustomerRepository.java
│   └── FileProcessingJobRepository.java
├── service/
│   ├── CsvFileParser.java
│   ├── ExcelFileParser.java
│   ├── FileParser.java
│   ├── FileProcessingService.java
│   ├── JmsConsumerService.java
│   ├── JmsProducerService.java
│   └── QuartzSchedulerService.java
└── FileProcessingApplication.java
```

## 🔌 API Endpoints

### File Upload (Import)

```bash
POST /api/files/upload
Content-Type: multipart/form-data

Parameters:
- file: MultipartFile (CSV or Excel)
- fileType: CSV | EXCEL
- username: string

Response:
{
  "success": true,
  "message": "File uploaded and queued for processing",
  "jobId": 1,
  "fileName": "customers.csv",
  "status": "QUEUED"
}
```

### Request Export

```bash
POST /api/files/export?fileType=CSV&username=john

Response:
{
  "success": true,
  "message": "Export request queued",
  "jobId": 2,
  "fileName": "export_2024-02-10T15-30-00.csv",
  "status": "QUEUED"
}
```

### Get Job Status

```bash
GET /api/files/jobs/{jobId}

Response:
{
  "id": 1,
  "fileName": "customers.csv",
  "fileType": "CSV",
  "processingType": "IMPORT",
  "status": "COMPLETED",
  "totalRecords": 1000,
  "processedRecords": 950,
  "failedRecords": 50,
  "createdAt": "2024-02-10T10:00:00",
  "completedAt": "2024-02-10T10:05:00"
}
```

### Get User Jobs

```bash
GET /api/files/jobs/user/{username}

Response: [array of FileProcessingJob objects]
```

### Download Exported File

```bash
GET /api/files/download/{jobId}

Response: File download
```

### Cancel Job

```bash
DELETE /api/files/jobs/{jobId}

Response:
{
  "success": true,
  "message": "Job cancelled successfully",
  "jobId": 1
}
```

### Scheduler Management

```bash
# Trigger immediate export
POST /api/files/schedule/export-now

# Pause scheduled job
POST /api/files/schedule/pause?jobName=dailyCustomerExport&groupName=export-jobs

# Resume scheduled job
POST /api/files/schedule/resume?jobName=dailyCustomerExport&groupName=export-jobs
```

## 🔄 Processing Flow

### Import Flow

```
1. User uploads file via REST API
2. File saved to upload directory
3. Job record created in database (status: QUEUED)
4. Message sent to JMS queue
5. JMS Consumer picks up message
6. File parsed and validated
7. Data inserted in chunks (batch processing)
8. Job status updated to COMPLETED/FAILED
```

### Export Flow

```
1. User requests export via REST API
2. Job record created (status: QUEUED)
3. Message sent to JMS queue
4. JMS Consumer fetches data from database
5. Data written to CSV/Excel file
6. Job status updated to COMPLETED
7. File available for download
```

### Scheduled Jobs

#### Daily Customer Export
- **Schedule**: Every day at 2:00 AM
- **Job Class**: `DailyCustomerExportJob`
- **Function**: Exports all active customers to CSV
- **Cron**: `0 0 2 * * ?`

#### File Cleanup
- **Schedule**: Every Sunday at 3:00 AM
- **Job Class**: `FileCleanupJob`
- **Function**: Archives files older than 30 days, deletes failed job files
- **Cron**: `0 0 3 ? * SUN`

## 📊 File Formats

### CSV Import Format

```csv
Customer ID,First Name,Last Name,Email,Phone Number,Address,City,State,Zip Code,Country,Date of Birth,Status
CUST001,John,Doe,john@email.com,555-0101,123 Main St,New York,NY,10001,USA,1985-05-15,ACTIVE
```

### Excel Import Format

Same columns as CSV with header row in first sheet.

## 🔧 Configuration

### JMS Configuration

```yaml
spring:
  activemq:
    broker-url: tcp://localhost:61616
    pool:
      max-connections: 10
  jms:
    template:
      delivery-mode: persistent
      priority: 100
```

**Concurrency**: 3-10 concurrent consumers
**Message TTL**: 1 hour
**Delivery Mode**: Persistent

### Quartz Configuration

```yaml
quartz:
  job-store-type: jdbc
  properties:
    org.quartz.threadPool.threadCount: 10
    org.quartz.jobStore.isClustered: true
```

**Thread Pool**: 10 threads
**Job Store**: JDBC (PostgreSQL)
**Clustering**: Enabled for horizontal scaling

### File Processing Configuration

```yaml
file-processing:
  upload-dir: ./uploads
  export-dir: ./exports
  archive-dir: ./archive
  chunk-size: 1000
  max-concurrent-jobs: 5
```

## 🐛 Monitoring & Troubleshooting

### Application Logs

```bash
tail -f logs/file-processing.log
```

### Check Job Status

```bash
# Database query
SELECT id, file_name, status, processed_records, total_records 
FROM file_processing_jobs 
ORDER BY created_at DESC 
LIMIT 10;
```

### ActiveMQ Queue Monitoring

Visit: http://localhost:8161/admin/queues.jsp

### Quartz Job Monitoring

```bash
# Check scheduled jobs
SELECT job_name, job_group, next_fire_time 
FROM qrtz_triggers 
WHERE sched_name = 'FileProcessingScheduler';
```

## 🚀 Production Deployment

### Docker Deployment

Create `Dockerfile`:

```dockerfile
FROM openjdk:17-jdk-slim
COPY target/file-processing-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Build and run:

```bash
docker build -t file-processing-app .
docker run -p 8080:8080 file-processing-app
```

### Environment Variables

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://prod-db:5432/fileprocessing
export SPRING_DATASOURCE_USERNAME=prod_user
export SPRING_DATASOURCE_PASSWORD=secure_password
export SPRING_ACTIVEMQ_BROKER_URL=tcp://prod-activemq:61616
```

## 📈 Performance Tuning

### Database Connection Pool

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 10
```

### JMS Consumer Concurrency

```java
@JmsListener(destination = "file.processing.queue", concurrency = "5-15")
```

### Batch Size

```yaml
spring:
  jpa:
    properties:
      hibernate:
        jdbc:
          batch_size: 50
```

## 🧪 Testing

### Sample cURL Commands

```bash
# Upload CSV file
curl -X POST http://localhost:8080/api/files/upload \
  -F "file=@customers.csv" \
  -F "fileType=CSV" \
  -F "username=testuser"

# Request export
curl -X POST "http://localhost:8080/api/files/export?fileType=CSV&username=testuser"

# Check job status
curl http://localhost:8080/api/files/jobs/1

# Download file
curl -O http://localhost:8080/api/files/download/2
```

## 📝 License

Enterprise File Processing System - Internal Use

## 🤝 Contributing

Contact the development team for contribution guidelines.

## 📞 Support

For issues and questions, contact: dev-team@enterprise.com
