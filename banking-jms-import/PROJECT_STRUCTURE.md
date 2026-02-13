# Project Structure Guide

This guide explains how to organize the provided files into a complete Spring Boot project.

## Directory Structure

Create the following directory structure:

```
file-processing/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .gitignore
├── README.md
├── QUICKSTART.md
├── ARCHITECTURE.md
├── FileProcessing_Postman_Collection.json
├── schema.sql
├── sample_customers.csv
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── enterprise/
│       │           └── fileprocessing/
│       │               ├── FileProcessingApplication.java
│       │               ├── config/
│       │               │   ├── AutowiringSpringBeanJobFactory.java
│       │               │   ├── JmsConfig.java
│       │               │   └── QuartzConfig.java
│       │               ├── controller/
│       │               │   └── FileProcessingController.java
│       │               ├── domain/
│       │               │   ├── Customer.java
│       │               │   └── FileProcessingJob.java
│       │               ├── dto/
│       │               │   ├── CustomerDTO.java
│       │               │   └── FileProcessingMessage.java
│       │               ├── job/
│       │               │   ├── DailyCustomerExportJob.java
│       │               │   └── FileCleanupJob.java
│       │               ├── repository/
│       │               │   ├── CustomerRepository.java
│       │               │   └── FileProcessingJobRepository.java
│       │               └── service/
│       │                   ├── CsvFileParser.java
│       │                   ├── ExcelFileParser.java
│       │                   ├── FileParser.java
│       │                   ├── FileProcessingService.java
│       │                   ├── JmsConsumerService.java
│       │                   ├── JmsProducerService.java
│       │                   └── QuartzSchedulerService.java
│       └── resources/
│           ├── application.yml
│           └── quartz.properties
├── uploads/
├── exports/
├── archive/
└── logs/
```

## File Organization Commands

Run these commands to organize the files:

```bash
# Create project root
mkdir -p file-processing
cd file-processing

# Create directory structure
mkdir -p src/main/java/com/enterprise/fileprocessing/{config,controller,domain,dto,job,repository,service}
mkdir -p src/main/resources
mkdir -p uploads exports archive logs

# Copy files to appropriate locations

# Root level files
cp pom.xml .
cp Dockerfile .
cp docker-compose.yml .
cp .gitignore .
cp README.md .
cp QUICKSTART.md .
cp ARCHITECTURE.md .
cp FileProcessing_Postman_Collection.json .
cp schema.sql .
cp sample_customers.csv .

# Main application
cp FileProcessingApplication.java src/main/java/com/enterprise/fileprocessing/

# Config package
cp AutowiringSpringBeanJobFactory.java src/main/java/com/enterprise/fileprocessing/config/
cp JmsConfig.java src/main/java/com/enterprise/fileprocessing/config/
cp QuartzConfig.java src/main/java/com/enterprise/fileprocessing/config/

# Controller package
cp FileProcessingController.java src/main/java/com/enterprise/fileprocessing/controller/

# Domain package
cp Customer.java src/main/java/com/enterprise/fileprocessing/domain/
cp FileProcessingJob.java src/main/java/com/enterprise/fileprocessing/domain/

# DTO package
cp CustomerDTO.java src/main/java/com/enterprise/fileprocessing/dto/
cp FileProcessingMessage.java src/main/java/com/enterprise/fileprocessing/dto/

# Job package
cp DailyCustomerExportJob.java src/main/java/com/enterprise/fileprocessing/job/
cp FileCleanupJob.java src/main/java/com/enterprise/fileprocessing/job/

# Repository package
cp CustomerRepository.java src/main/java/com/enterprise/fileprocessing/repository/
cp FileProcessingJobRepository.java src/main/java/com/enterprise/fileprocessing/repository/

# Service package
cp CsvFileParser.java src/main/java/com/enterprise/fileprocessing/service/
cp ExcelFileParser.java src/main/java/com/enterprise/fileprocessing/service/
cp FileParser.java src/main/java/com/enterprise/fileprocessing/service/
cp FileProcessingService.java src/main/java/com/enterprise/fileprocessing/service/
cp JmsConsumerService.java src/main/java/com/enterprise/fileprocessing/service/
cp JmsProducerService.java src/main/java/com/enterprise/fileprocessing/service/
cp QuartzSchedulerService.java src/main/java/com/enterprise/fileprocessing/service/

# Resources
cp application.yml src/main/resources/
cp quartz.properties src/main/resources/
```

## Automated Setup Script

You can also use this bash script to automate the setup:

```bash
#!/bin/bash

# Create project structure
mkdir -p file-processing
cd file-processing

# Create all directories
mkdir -p src/main/java/com/enterprise/fileprocessing/{config,controller,domain,dto,job,repository,service}
mkdir -p src/main/resources
mkdir -p uploads exports archive logs

echo "✓ Created directory structure"

# Move files (assuming you're running from where all files are located)
mv FileProcessingApplication.java src/main/java/com/enterprise/fileprocessing/
mv {AutowiringSpringBeanJobFactory,JmsConfig,QuartzConfig}.java src/main/java/com/enterprise/fileprocessing/config/
mv FileProcessingController.java src/main/java/com/enterprise/fileprocessing/controller/
mv {Customer,FileProcessingJob}.java src/main/java/com/enterprise/fileprocessing/domain/
mv {CustomerDTO,FileProcessingMessage}.java src/main/java/com/enterprise/fileprocessing/dto/
mv {DailyCustomerExportJob,FileCleanupJob}.java src/main/java/com/enterprise/fileprocessing/job/
mv {CustomerRepository,FileProcessingJobRepository}.java src/main/java/com/enterprise/fileprocessing/repository/
mv {CsvFileParser,ExcelFileParser,FileParser,FileProcessingService,JmsConsumerService,JmsProducerService,QuartzSchedulerService}.java src/main/java/com/enterprise/fileprocessing/service/
mv {application.yml,quartz.properties} src/main/resources/

echo "✓ Organized Java and resource files"

# Keep these at root
# pom.xml, Dockerfile, docker-compose.yml, .gitignore, README.md, etc.

echo "✓ Project setup complete!"
echo ""
echo "Next steps:"
echo "1. Review application.yml and update database credentials"
echo "2. Run: mvn clean install"
echo "3. Start dependencies: docker-compose up -d postgres activemq"
echo "4. Run application: mvn spring-boot:run"
```

Save this as `setup-project.sh`, make it executable (`chmod +x setup-project.sh`), and run it.

## Verification

After organizing files, verify the structure:

```bash
# Verify directory structure
tree -L 5 src/

# Should show proper package organization
```

## Building and Running

Once files are organized:

```bash
# Build
mvn clean install

# Run with Docker Compose (easiest)
docker-compose up -d

# OR run manually
# 1. Start PostgreSQL and ActiveMQ
docker-compose up -d postgres activemq

# 2. Run Spring Boot app
mvn spring-boot:run
```

## IDE Import

### IntelliJ IDEA
1. Open IntelliJ
2. File → Open
3. Select the `file-processing` directory
4. IntelliJ will auto-detect Maven project
5. Wait for dependencies to download

### Eclipse
1. File → Import → Existing Maven Projects
2. Browse to `file-processing` directory
3. Select pom.xml
4. Finish

### VS Code
1. Open folder: `file-processing`
2. Install Java Extension Pack
3. VS Code will detect Maven project
4. Dependencies auto-download

## Package Naming Convention

All classes follow this package structure:

- **com.enterprise.fileprocessing** - Main application
- **com.enterprise.fileprocessing.config** - Configuration classes
- **com.enterprise.fileprocessing.controller** - REST controllers
- **com.enterprise.fileprocessing.domain** - Entity classes
- **com.enterprise.fileprocessing.dto** - Data Transfer Objects
- **com.enterprise.fileprocessing.job** - Quartz job classes
- **com.enterprise.fileprocessing.repository** - JPA repositories
- **com.enterprise.fileprocessing.service** - Business logic

## Common Issues

### Issue: Package declaration error
**Solution**: Ensure each Java file is in the correct directory matching its package declaration.

### Issue: Cannot find application.yml
**Solution**: Verify application.yml is in `src/main/resources/`

### Issue: Maven dependencies not downloading
**Solution**: Run `mvn clean install -U` to force update

### Issue: Port conflicts
**Solution**: Change ports in docker-compose.yml or application.yml

## Testing the Setup

```bash
# Test compilation
mvn clean compile

# Run tests (if any)
mvn test

# Package application
mvn package

# Verify JAR created
ls -lh target/file-processing-1.0.0.jar
```

## Ready to Deploy?

Follow the QUICKSTART.md for running the application!
