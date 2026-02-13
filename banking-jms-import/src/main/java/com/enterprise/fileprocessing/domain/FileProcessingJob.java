package com.enterprise.fileprocessing.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity representing a file processing job
 */
@Entity
@Table(name = "file_processing_jobs", indexes = {
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_created_at", columnList = "createdAt")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileProcessingJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String filePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FileType fileType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProcessingType processingType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;

    @Column(nullable = false)
    private Long totalRecords;

    @Column(nullable = false)
    private Long processedRecords;

    @Column(nullable = false)
    private Long failedRecords;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime startedAt;

    @Column
    private LocalDateTime completedAt;

    @Column
    private String createdBy;

    @Column
    private String jmsMessageId;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = JobStatus.PENDING;
        }
        if (totalRecords == null) {
            totalRecords = 0L;
        }
        if (processedRecords == null) {
            processedRecords = 0L;
        }
        if (failedRecords == null) {
            failedRecords = 0L;
        }
    }

    public enum FileType {
        CSV, EXCEL, JSON, XML
    }

    public enum ProcessingType {
        IMPORT, EXPORT
    }

    public enum JobStatus {
        PENDING,
        QUEUED,
        PROCESSING,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    public void incrementProcessedRecords() {
        this.processedRecords++;
    }

    public void incrementFailedRecords() {
        this.failedRecords++;
    }

    public double getProgress() {
        if (totalRecords == 0) {
            return 0.0;
        }
        return ((double) processedRecords / totalRecords) * 100;
    }
}
