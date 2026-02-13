package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.domain.FileProcessingJob;
import com.enterprise.fileprocessing.domain.FileProcessingJob.JobStatus;
import com.enterprise.fileprocessing.dto.FileProcessingMessage;
import com.enterprise.fileprocessing.repository.FileProcessingJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Main service for file processing operations
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class FileProcessingService {

    private final FileProcessingJobRepository jobRepository;
    private final JmsProducerService jmsProducerService;

    @Value("${file-processing.upload-dir}")
    private String uploadDir;

    @Value("${file-processing.export-dir}")
    private String exportDir;

    @Value("${file-processing.chunk-size}")
    private int defaultChunkSize;

    /**
     * Upload and queue file for import processing
     */
    @Transactional
    public FileProcessingJob uploadAndProcessFile(MultipartFile file, 
                                                  String createdBy,
                                                  FileProcessingJob.FileType fileType) 
            throws IOException {
        
        log.info("Starting file upload and processing for: {}", file.getOriginalFilename());

        // Validate file
        validateFile(file, fileType);

        // Create upload directory if not exists
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String uniqueFilename = UUID.randomUUID().toString() + extension;
        Path filePath = uploadPath.resolve(uniqueFilename);

        // Save file to disk
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        log.info("File saved to: {}", filePath);

        // Create job record
        FileProcessingJob job = FileProcessingJob.builder()
                .fileName(originalFilename)
                .filePath(filePath.toString())
                .fileType(fileType)
                .processingType(FileProcessingJob.ProcessingType.IMPORT)
                .status(JobStatus.QUEUED)
                .totalRecords(0L)
                .processedRecords(0L)
                .failedRecords(0L)
                .createdBy(createdBy)
                .build();

        job = jobRepository.save(job);
        log.info("Created job record with ID: {}", job.getId());

        // Send to JMS queue for async processing
        FileProcessingMessage message = FileProcessingMessage.builder()
                .jobId(job.getId())
                .fileName(originalFilename)
                .filePath(filePath.toString())
                .fileType(fileType)
                .processingType(FileProcessingJob.ProcessingType.IMPORT)
                .createdBy(createdBy)
                .chunkSize(defaultChunkSize)
                .build();

        jmsProducerService.sendFileProcessingMessage(message);
        log.info("File processing message sent to queue for job ID: {}", job.getId());

        return job;
    }

    /**
     * Request file export
     */
    @Transactional
    public FileProcessingJob requestExport(FileProcessingJob.FileType fileType, 
                                          String createdBy) throws IOException {
        
        log.info("Creating export request for file type: {}", fileType);

        // Create export directory if not exists
        Path exportPath = Paths.get(exportDir);
        if (!Files.exists(exportPath)) {
            Files.createDirectories(exportPath);
        }

        // Generate filename
        String timestamp = LocalDateTime.now().toString()
                .replaceAll(":", "-").substring(0, 19);
        String extension = fileType == FileProcessingJob.FileType.CSV ? ".csv" : ".xlsx";
        String fileName = "export_" + timestamp + extension;
        Path filePath = exportPath.resolve(fileName);

        // Create job record
        FileProcessingJob job = FileProcessingJob.builder()
                .fileName(fileName)
                .filePath(filePath.toString())
                .fileType(fileType)
                .processingType(FileProcessingJob.ProcessingType.EXPORT)
                .status(JobStatus.QUEUED)
                .totalRecords(0L)
                .processedRecords(0L)
                .failedRecords(0L)
                .createdBy(createdBy)
                .build();

        job = jobRepository.save(job);
        log.info("Created export job with ID: {}", job.getId());

        // Send to JMS queue
        FileProcessingMessage message = FileProcessingMessage.builder()
                .jobId(job.getId())
                .fileName(fileName)
                .filePath(filePath.toString())
                .fileType(fileType)
                .processingType(FileProcessingJob.ProcessingType.EXPORT)
                .createdBy(createdBy)
                .chunkSize(defaultChunkSize)
                .build();

        jmsProducerService.sendFileProcessingMessage(message);
        log.info("Export request queued for job ID: {}", job.getId());

        return job;
    }

    /**
     * Get job status by ID
     */
    public FileProcessingJob getJobStatus(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found: " + jobId));
    }

    /**
     * Get all jobs for a user
     */
    public List<FileProcessingJob> getUserJobs(String username) {
        return jobRepository.findByCreatedByOrderByCreatedAtDesc(username);
    }

    /**
     * Get jobs by status
     */
    public List<FileProcessingJob> getJobsByStatus(JobStatus status) {
        return jobRepository.findByStatus(status);
    }

    /**
     * Cancel a pending job
     */
    @Transactional
    public void cancelJob(Long jobId) {
        FileProcessingJob job = getJobStatus(jobId);
        
        if (job.getStatus() == JobStatus.PROCESSING) {
            throw new IllegalStateException("Cannot cancel job that is already processing");
        }
        
        job.setStatus(JobStatus.CANCELLED);
        job.setCompletedAt(LocalDateTime.now());
        jobRepository.save(job);
        
        log.info("Cancelled job ID: {}", jobId);
    }

    private void validateFile(MultipartFile file, FileProcessingJob.FileType fileType) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("Invalid filename");
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf(".") + 1)
                .toLowerCase();
        
        boolean validExtension = switch (fileType) {
            case CSV -> extension.equals("csv");
            case EXCEL -> extension.equals("xlsx") || extension.equals("xls");
            case JSON -> extension.equals("json");
            case XML -> extension.equals("xml");
        };

        if (!validExtension) {
            throw new IllegalArgumentException(
                "Invalid file type. Expected: " + fileType + ", Got: " + extension);
        }

        log.debug("File validation passed for: {}", originalFilename);
    }
}
