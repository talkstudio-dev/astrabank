package com.enterprise.fileprocessing.job;

import com.enterprise.fileprocessing.domain.FileProcessingJob;
import com.enterprise.fileprocessing.repository.FileProcessingJobRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Quartz job for archiving old files and cleaning up processed data
 */
@Component
@Slf4j
public class FileCleanupJob implements Job {

    @Autowired
    private FileProcessingJobRepository jobRepository;

    @Value("${file-processing.upload-dir}")
    private String uploadDir;

    @Value("${file-processing.export-dir}")
    private String exportDir;

    @Value("${file-processing.archive-dir}")
    private String archiveDir;

    private static final int ARCHIVE_DAYS = 30; // Archive files older than 30 days

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.info("Starting scheduled file cleanup job");

        try {
            // Create archive directory if not exists
            Path archivePath = Paths.get(archiveDir);
            if (!Files.exists(archivePath)) {
                Files.createDirectories(archivePath);
            }

            // Find completed jobs older than retention period
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(ARCHIVE_DAYS);
            List<FileProcessingJob> oldJobs = jobRepository.findByCreatedAtBetween(
                    LocalDateTime.MIN, cutoffDate);

            int archivedCount = 0;
            int deletedCount = 0;

            for (FileProcessingJob job : oldJobs) {
                if (job.getStatus() == FileProcessingJob.JobStatus.COMPLETED) {
                    try {
                        File sourceFile = new File(job.getFilePath());
                        
                        if (sourceFile.exists()) {
                            // Archive the file
                            String archiveFileName = job.getId() + "_" + job.getFileName();
                            Path targetPath = archivePath.resolve(archiveFileName);
                            
                            Files.move(sourceFile.toPath(), targetPath, 
                                StandardCopyOption.REPLACE_EXISTING);
                            
                            log.debug("Archived file: {} to {}", 
                                job.getFileName(), targetPath);
                            archivedCount++;
                        }
                        
                    } catch (IOException e) {
                        log.error("Error archiving file for job {}: {}", 
                            job.getId(), e.getMessage());
                    }
                }
            }

            // Clean up old failed job files
            List<FileProcessingJob> failedJobs = jobRepository.findByStatus(
                FileProcessingJob.JobStatus.FAILED);
            
            for (FileProcessingJob job : failedJobs) {
                LocalDateTime failedDate = job.getCompletedAt();
                if (failedDate != null && failedDate.isBefore(cutoffDate)) {
                    try {
                        File failedFile = new File(job.getFilePath());
                        if (failedFile.exists() && failedFile.delete()) {
                            deletedCount++;
                            log.debug("Deleted failed job file: {}", job.getFileName());
                        }
                    } catch (Exception e) {
                        log.error("Error deleting failed file for job {}: {}", 
                            job.getId(), e.getMessage());
                    }
                }
            }

            log.info("File cleanup completed. Archived: {}, Deleted: {}", 
                archivedCount, deletedCount);

            // Calculate and log storage statistics
            logStorageStatistics();

        } catch (Exception e) {
            log.error("Error in file cleanup job", e);
            throw new JobExecutionException("File cleanup job failed", e);
        }
    }

    private void logStorageStatistics() {
        try {
            long uploadSize = FileUtils.sizeOfDirectory(new File(uploadDir));
            long exportSize = FileUtils.sizeOfDirectory(new File(exportDir));
            long archiveSize = FileUtils.sizeOfDirectory(new File(archiveDir));

            log.info("Storage Statistics - Upload: {} MB, Export: {} MB, Archive: {} MB",
                    uploadSize / (1024 * 1024),
                    exportSize / (1024 * 1024),
                    archiveSize / (1024 * 1024));
        } catch (Exception e) {
            log.error("Error calculating storage statistics", e);
        }
    }
}
