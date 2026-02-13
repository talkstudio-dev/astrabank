package com.enterprise.fileprocessing.job;

import com.enterprise.fileprocessing.domain.Customer;
import com.enterprise.fileprocessing.domain.FileProcessingJob;
import com.enterprise.fileprocessing.dto.FileProcessingMessage;
import com.enterprise.fileprocessing.repository.CustomerRepository;
import com.enterprise.fileprocessing.repository.FileProcessingJobRepository;
import com.enterprise.fileprocessing.service.JmsProducerService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Quartz job for scheduled daily customer data export
 */
@Component
@Slf4j
public class DailyCustomerExportJob implements Job {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private FileProcessingJobRepository jobRepository;

    @Autowired
    private JmsProducerService jmsProducerService;

    @Value("${file-processing.export-dir}")
    private String exportDir;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.info("Starting scheduled daily customer export job");

        try {
            // Create export directory if not exists
            Path exportPath = Paths.get(exportDir);
            if (!Files.exists(exportPath)) {
                Files.createDirectories(exportPath);
            }

            // Generate filename with timestamp
            String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fileName = "customers_export_" + timestamp + ".csv";
            String filePath = exportPath.resolve(fileName).toString();

            // Get active customers count
            Long totalCustomers = customerRepository.countByStatus(Customer.CustomerStatus.ACTIVE);

            // Create job record
            FileProcessingJob job = FileProcessingJob.builder()
                    .fileName(fileName)
                    .filePath(filePath)
                    .fileType(FileProcessingJob.FileType.CSV)
                    .processingType(FileProcessingJob.ProcessingType.EXPORT)
                    .status(FileProcessingJob.JobStatus.QUEUED)
                    .totalRecords(totalCustomers)
                    .processedRecords(0L)
                    .failedRecords(0L)
                    .createdBy("SYSTEM_SCHEDULER")
                    .build();

            job = jobRepository.save(job);
            log.info("Created export job with ID: {}", job.getId());

            // Send to JMS queue for async processing
            FileProcessingMessage message = FileProcessingMessage.builder()
                    .jobId(job.getId())
                    .fileName(fileName)
                    .filePath(filePath)
                    .fileType(FileProcessingJob.FileType.CSV)
                    .processingType(FileProcessingJob.ProcessingType.EXPORT)
                    .createdBy("SYSTEM_SCHEDULER")
                    .chunkSize(1000)
                    .build();

            jmsProducerService.sendFileProcessingMessage(message);
            log.info("Successfully queued daily export job ID: {}", job.getId());

        } catch (Exception e) {
            log.error("Error in daily customer export job", e);
            throw new JobExecutionException("Daily export job failed", e);
        }
    }
}
