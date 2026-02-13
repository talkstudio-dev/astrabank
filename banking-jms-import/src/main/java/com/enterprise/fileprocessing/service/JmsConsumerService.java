package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.domain.Customer;
import com.enterprise.fileprocessing.domain.FileProcessingJob;
import com.enterprise.fileprocessing.domain.FileProcessingJob.JobStatus;
import com.enterprise.fileprocessing.dto.CustomerDTO;
import com.enterprise.fileprocessing.dto.FileProcessingMessage;
import com.enterprise.fileprocessing.repository.CustomerRepository;
import com.enterprise.fileprocessing.repository.FileProcessingJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JMS Consumer service for processing file messages
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class JmsConsumerService {

    private final FileProcessingJobRepository jobRepository;
    private final CustomerRepository customerRepository;
    private final List<FileParser> fileParsers;

    @JmsListener(destination = "file.processing.queue", concurrency = "3-10")
    @Transactional
    public void processFileMessage(FileProcessingMessage message) {
        log.info("Received file processing message for job ID: {}", message.getJobId());

        FileProcessingJob job = jobRepository.findById(message.getJobId())
                .orElseThrow(() -> new RuntimeException("Job not found: " + message.getJobId()));

        try {
            job.setStatus(JobStatus.PROCESSING);
            job.setStartedAt(LocalDateTime.now());
            job.setJmsMessageId(message.getJobId().toString());
            jobRepository.save(job);

            if (message.getProcessingType() == FileProcessingJob.ProcessingType.IMPORT) {
                processImport(job, message);
            } else {
                processExport(job, message);
            }

            job.setStatus(JobStatus.COMPLETED);
            job.setCompletedAt(LocalDateTime.now());
            log.info("Successfully completed job ID: {}", job.getId());

        } catch (Exception e) {
            log.error("Error processing job ID: {}", job.getId(), e);
            job.setStatus(JobStatus.FAILED);
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(LocalDateTime.now());
        } finally {
            jobRepository.save(job);
        }
    }

    private void processImport(FileProcessingJob job, FileProcessingMessage message) 
            throws Exception {
        log.info("Processing import for job ID: {}", job.getId());

        FileParser parser = fileParsers.stream()
                .filter(p -> p.supports(message.getFileType().name()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                    "No parser found for file type: " + message.getFileType()));

        List<CustomerDTO> customerDTOs = parser.parseFile(message.getFilePath());
        job.setTotalRecords((long) customerDTOs.size());

        int chunkSize = message.getChunkSize() != null ? message.getChunkSize() : 100;
        List<Customer> batch = new ArrayList<>();

        for (CustomerDTO dto : customerDTOs) {
            try {
                // Check for duplicates
                if (customerRepository.existsByCustomerId(dto.getCustomerId())) {
                    log.warn("Duplicate customer ID found: {}", dto.getCustomerId());
                    job.incrementFailedRecords();
                    continue;
                }

                if (customerRepository.existsByEmail(dto.getEmail())) {
                    log.warn("Duplicate email found: {}", dto.getEmail());
                    job.incrementFailedRecords();
                    continue;
                }

                Customer customer = dto.toEntity();
                batch.add(customer);
                job.incrementProcessedRecords();

                // Batch save for performance
                if (batch.size() >= chunkSize) {
                    customerRepository.saveAll(batch);
                    jobRepository.save(job);
                    batch.clear();
                    log.debug("Saved batch of {} customers", chunkSize);
                }

            } catch (Exception e) {
                log.error("Error processing customer: {}", dto.getCustomerId(), e);
                job.incrementFailedRecords();
            }
        }

        // Save remaining records
        if (!batch.isEmpty()) {
            customerRepository.saveAll(batch);
            log.info("Saved final batch of {} customers", batch.size());
        }

        log.info("Import completed. Processed: {}, Failed: {}", 
            job.getProcessedRecords(), job.getFailedRecords());
    }

    private void processExport(FileProcessingJob job, FileProcessingMessage message) 
            throws Exception {
        log.info("Processing export for job ID: {}", job.getId());

        List<Customer> customers = customerRepository.findAll();
        List<CustomerDTO> customerDTOs = customers.stream()
                .map(CustomerDTO::fromEntity)
                .toList();

        job.setTotalRecords((long) customerDTOs.size());

        FileParser parser = fileParsers.stream()
                .filter(p -> p.supports(message.getFileType().name()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                    "No parser found for file type: " + message.getFileType()));

        parser.writeFile(message.getFilePath(), customerDTOs);
        job.setProcessedRecords((long) customerDTOs.size());

        log.info("Export completed. Total records: {}", job.getProcessedRecords());
    }
}
