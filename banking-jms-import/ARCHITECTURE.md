# Architecture & Design Document

## System Overview

The Enterprise File Processing System is a scalable, asynchronous file import/export solution built on Spring Framework with JMS message queuing and batch scheduling capabilities.

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client Layer                             │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │ Web Browser  │  │   Postman    │  │  cURL/API    │          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                      REST API Layer                              │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │         FileProcessingController                          │   │
│  │  - Upload File       - Request Export                     │   │
│  │  - Get Job Status    - Download File                      │   │
│  │  - Scheduler Control - Cancel Job                         │   │
│  └──────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
                              │
                ┌─────────────┴─────────────┐
                ▼                           ▼
┌───────────────────────────┐   ┌───────────────────────────┐
│   Service Layer           │   │   Scheduler Layer         │
│  ┌────────────────────┐   │   │  ┌────────────────────┐   │
│  │FileProcessing      │   │   │  │Quartz Scheduler    │   │
│  │Service             │   │   │  │Service             │   │
│  └────────────────────┘   │   │  └────────────────────┘   │
│           │               │   │           │               │
│           ▼               │   │           ▼               │
│  ┌────────────────────┐   │   │  ┌────────────────────┐   │
│  │JMS Producer        │   │   │  │Daily Export Job    │   │
│  │Service             │───┼───┼──│File Cleanup Job    │   │
│  └────────────────────┘   │   │  └────────────────────┘   │
└───────────────────────────┘   └───────────────────────────┘
                │                             │
                └──────────┬──────────────────┘
                           ▼
          ┌────────────────────────────────────────┐
          │      Message Queue (ActiveMQ)          │
          │  Queue: file.processing.queue          │
          │  - Persistent Messages                 │
          │  - Priority Support                    │
          │  - 3-10 Concurrent Consumers          │
          └────────────────────────────────────────┘
                           │
                           ▼
          ┌────────────────────────────────────────┐
          │      JMS Consumer Service              │
          │  ┌──────────────────────────────────┐  │
          │  │  Message Listener                │  │
          │  │  - Process Import                │  │
          │  │  - Process Export                │  │
          │  │  - Update Job Status             │  │
          │  └──────────────────────────────────┘  │
          └────────────────────────────────────────┘
                           │
                ┌──────────┴──────────┐
                ▼                     ▼
    ┌──────────────────┐    ┌──────────────────┐
    │  File Parsers    │    │  Repository Layer│
    │  ┌────────────┐  │    │  ┌────────────┐  │
    │  │CSV Parser  │  │    │  │Job Repo    │  │
    │  │Excel Parser│  │    │  │Customer    │  │
    │  └────────────┘  │    │  │Repo        │  │
    └──────────────────┘    └──────────────────┘
                                     │
                                     ▼
                   ┌─────────────────────────────────┐
                   │   Database (PostgreSQL)         │
                   │  - customers                    │
                   │  - file_processing_jobs         │
                   │  - qrtz_* (Quartz tables)       │
                   └─────────────────────────────────┘
```

## Component Details

### 1. REST API Layer
- **Technology**: Spring MVC
- **Endpoints**: RESTful APIs for file operations
- **Responsibilities**:
  - File upload handling
  - Job status queries
  - File downloads
  - Scheduler management

### 2. Service Layer

#### FileProcessingService
- Orchestrates file upload and export requests
- Creates job records
- Validates files
- Manages file storage

#### JMS Producer Service
- Sends messages to ActiveMQ queue
- Supports priority messaging
- Sets message properties and TTL

#### JMS Consumer Service
- Listens to processing queue
- Processes import/export operations
- Updates job status
- Handles errors and retries

### 3. Scheduler Layer (Quartz)

#### Jobs
- **DailyCustomerExportJob**: Automated daily exports
- **FileCleanupJob**: Archive old files, cleanup failed jobs

#### Features
- JDBC job store for persistence
- Clustered mode for HA
- Cron-based scheduling
- Dynamic job management

### 4. File Parsers

#### Strategy Pattern
- `FileParser` interface
- `CsvFileParser` implementation
- `ExcelFileParser` implementation

#### Features
- Streaming for large files
- Validation
- Batch processing
- Error handling

### 5. Data Layer

#### Entities
- `Customer`: Customer data
- `FileProcessingJob`: Job tracking

#### Repositories
- Spring Data JPA
- Custom queries
- Pagination support

### 6. Message Queue (ActiveMQ)

#### Configuration
- Persistent messages
- Priority queue
- Concurrent consumers (3-10)
- Message TTL: 1 hour

## Design Patterns

### 1. Strategy Pattern
Used in file parsers to support different file formats:
```java
interface FileParser {
    List<CustomerDTO> parseFile(String path);
    void writeFile(String path, List<CustomerDTO> data);
    boolean supports(String fileType);
}
```

### 2. Producer-Consumer Pattern
JMS implementation:
- Producer: FileProcessingService → JmsProducerService
- Consumer: JmsConsumerService with concurrent message listeners

### 3. Template Method Pattern
Quartz job execution:
```java
abstract class BaseJob implements Job {
    public void execute(JobExecutionContext context) {
        // Template method
    }
}
```

### 4. Repository Pattern
Data access abstraction:
```java
interface CustomerRepository extends JpaRepository<Customer, Long> {
    // Custom queries
}
```

## Data Flow Diagrams

### Import Flow
```
User → REST API → Service Layer → JMS Queue
                                      ↓
                                 Consumer
                                      ↓
                           ┌──────────┴──────────┐
                           ▼                     ▼
                    File Parser            Database
                           │                     │
                           └──────────┬──────────┘
                                      ▼
                              Update Job Status
```

### Export Flow
```
User/Scheduler → REST API → Service Layer → JMS Queue
                                                 ↓
                                            Consumer
                                                 ↓
                                  ┌──────────────┴──────────────┐
                                  ▼                             ▼
                             Database                    File Writer
                                  │                             │
                                  └──────────────┬──────────────┘
                                                 ▼
                                        Update Job & File Path
```

## Scalability Considerations

### Horizontal Scaling
1. **Application Servers**: Multiple instances with load balancer
2. **JMS Consumers**: Configurable concurrency (3-10 per instance)
3. **Quartz Clustering**: Multiple schedulers with shared JDBC store

### Vertical Scaling
1. **Database Connection Pool**: Tunable (default: 10)
2. **Thread Pool**: Quartz threads (default: 10)
3. **JVM Heap**: Configurable based on file sizes

### Performance Optimization
1. **Batch Processing**: Chunk size configurable (default: 1000)
2. **JDBC Batch Size**: Hibernate batch inserts (default: 20)
3. **File Streaming**: For large files
4. **Async Processing**: Non-blocking operations

## Security Considerations

### Current Implementation
- Basic authentication placeholder (username in requests)
- File validation by type and extension
- Path traversal prevention

### Recommendations for Production
1. **Authentication**: Spring Security with JWT
2. **Authorization**: Role-based access control
3. **Encryption**: 
   - TLS for API endpoints
   - Database encryption at rest
   - ActiveMQ SSL/TLS
4. **Input Validation**: Enhanced file content validation
5. **Audit Logging**: Track all file operations

## Monitoring & Observability

### Logging
- SLF4J with Logback
- Log levels: DEBUG, INFO, ERROR
- File rotation

### Metrics (via Spring Actuator)
- `/actuator/health`: Application health
- `/actuator/metrics`: JVM and application metrics
- `/actuator/scheduledtasks`: Quartz job status

### Recommended Additions
1. **Application Performance Monitoring**: New Relic, Datadog
2. **Distributed Tracing**: Zipkin, Jaeger
3. **Log Aggregation**: ELK Stack
4. **Alerting**: Prometheus + Grafana

## Failure Scenarios & Recovery

### Scenario 1: Database Unavailable
- **Impact**: Job creation fails
- **Recovery**: Retry mechanism, circuit breaker
- **Mitigation**: Database clustering, read replicas

### Scenario 2: ActiveMQ Down
- **Impact**: Messages not queued
- **Recovery**: Persistent queue, messages restored on restart
- **Mitigation**: ActiveMQ clustering, master-slave setup

### Scenario 3: File Parsing Error
- **Impact**: Individual job fails
- **Recovery**: Job status updated to FAILED, error logged
- **Mitigation**: Enhanced validation, partial success handling

### Scenario 4: Disk Full
- **Impact**: File upload/export fails
- **Recovery**: File cleanup job runs
- **Mitigation**: Monitoring, automated cleanup, cloud storage

## Future Enhancements

### Phase 2
1. **Additional File Formats**: JSON, XML parsers
2. **File Compression**: ZIP, GZIP support
3. **Data Transformation**: Custom field mapping
4. **Webhooks**: Notification on job completion

### Phase 3
1. **Cloud Storage Integration**: S3, Azure Blob
2. **Streaming Processing**: Apache Kafka integration
3. **Real-time Progress**: WebSocket updates
4. **Advanced Scheduling**: Dynamic cron expressions

### Phase 4
1. **Multi-tenancy**: Organization isolation
2. **Audit Trail**: Complete operation history
3. **Data Validation Rules**: Business rule engine
4. **Report Generation**: PDF reports on processed data

## Technology Stack Summary

| Component | Technology | Version |
|-----------|------------|---------|
| Framework | Spring Boot | 3.2.2 |
| Language | Java | 17 |
| Database | PostgreSQL | 12+ |
| Message Queue | ActiveMQ | 5.16+ |
| Scheduler | Quartz | 2.3.2 |
| ORM | Hibernate/JPA | 6.x |
| Build Tool | Maven | 3.6+ |
| Container | Docker | 20.10+ |

## Conclusion

This architecture provides a robust, scalable foundation for enterprise file processing with clear separation of concerns, asynchronous processing, and automated batch operations. The system is designed for high availability, maintainability, and future enhancements.
