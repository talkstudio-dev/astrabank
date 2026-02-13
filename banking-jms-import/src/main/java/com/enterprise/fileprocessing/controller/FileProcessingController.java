package com.enterprise.fileprocessing.controller;

import com.enterprise.fileprocessing.domain.FileProcessingJob;
import com.enterprise.fileprocessing.domain.FileProcessingJob.FileType;
import com.enterprise.fileprocessing.domain.FileProcessingJob.JobStatus;
import com.enterprise.fileprocessing.service.FileProcessingService;
import com.enterprise.fileprocessing.service.QuartzSchedulerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.SchedulerException;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for file processing operations
 */
@RestController
@RequestMapping("/files")
@Slf4j
@RequiredArgsConstructor
public class FileProcessingController {

    private final FileProcessingService fileProcessingService;
    private final QuartzSchedulerService schedulerService;

    /**
     * Upload file for import processing
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("fileType") FileType fileType,
            @RequestParam(value = "username", defaultValue = "anonymous") String username) {
        
        try {
            log.info("Received file upload request: {} from user: {}", 
                file.getOriginalFilename(), username);
            
            FileProcessingJob job = fileProcessingService.uploadAndProcessFile(
                file, username, fileType);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "File uploaded and queued for processing");
            response.put("jobId", job.getId());
            response.put("fileName", job.getFileName());
            response.put("status", job.getStatus());
            
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            log.error("Error uploading file", e);
            return createErrorResponse("File upload failed: " + e.getMessage(), 
                HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IllegalArgumentException e) {
            log.error("Invalid file upload request", e);
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Request data export
     */
    @PostMapping("/export")
    public ResponseEntity<Map<String, Object>> requestExport(
            @RequestParam("fileType") FileType fileType,
            @RequestParam(value = "username", defaultValue = "anonymous") String username) {
        
        try {
            log.info("Received export request for type: {} from user: {}", 
                fileType, username);
            
            FileProcessingJob job = fileProcessingService.requestExport(fileType, username);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Export request queued");
            response.put("jobId", job.getId());
            response.put("fileName", job.getFileName());
            response.put("status", job.getStatus());
            
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            log.error("Error creating export request", e);
            return createErrorResponse("Export request failed: " + e.getMessage(), 
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get job status by ID
     */
    @GetMapping("/jobs/{jobId}")
    public ResponseEntity<FileProcessingJob> getJobStatus(@PathVariable Long jobId) {
        try {
            FileProcessingJob job = fileProcessingService.getJobStatus(jobId);
            return ResponseEntity.ok(job);
        } catch (RuntimeException e) {
            log.error("Job not found: {}", jobId);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get all jobs for a user
     */
    @GetMapping("/jobs/user/{username}")
    public ResponseEntity<List<FileProcessingJob>> getUserJobs(
            @PathVariable String username) {
        List<FileProcessingJob> jobs = fileProcessingService.getUserJobs(username);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get jobs by status
     */
    @GetMapping("/jobs/status/{status}")
    public ResponseEntity<List<FileProcessingJob>> getJobsByStatus(
            @PathVariable JobStatus status) {
        List<FileProcessingJob> jobs = fileProcessingService.getJobsByStatus(status);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Download processed file
     */
    @GetMapping("/download/{jobId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long jobId) {
        try {
            FileProcessingJob job = fileProcessingService.getJobStatus(jobId);
            
            if (job.getStatus() != JobStatus.COMPLETED) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
            
            if (job.getProcessingType() != FileProcessingJob.ProcessingType.EXPORT) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
            
            File file = new File(job.getFilePath());
            if (!file.exists()) {
                return ResponseEntity.notFound().build();
            }
            
            Resource resource = new FileSystemResource(file);
            
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "attachment; filename=\"" + job.getFileName() + "\"")
                    .body(resource);
                    
        } catch (Exception e) {
            log.error("Error downloading file for job: {}", jobId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Cancel a pending job
     */
    @DeleteMapping("/jobs/{jobId}")
    public ResponseEntity<Map<String, Object>> cancelJob(@PathVariable Long jobId) {
        try {
            fileProcessingService.cancelJob(jobId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Job cancelled successfully");
            response.put("jobId", jobId);
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalStateException e) {
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (RuntimeException e) {
            return createErrorResponse("Job not found", HttpStatus.NOT_FOUND);
        }
    }

    /**
     * Trigger immediate export job (Quartz)
     */
    @PostMapping("/schedule/export-now")
    public ResponseEntity<Map<String, Object>> triggerImmediateExport() {
        try {
            schedulerService.scheduleImmediateExport();
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Immediate export job scheduled");
            
            return ResponseEntity.ok(response);
            
        } catch (SchedulerException e) {
            log.error("Error scheduling immediate export", e);
            return createErrorResponse("Failed to schedule export: " + e.getMessage(), 
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Pause a scheduled job
     */
    @PostMapping("/schedule/pause")
    public ResponseEntity<Map<String, Object>> pauseScheduledJob(
            @RequestParam String jobName,
            @RequestParam String groupName) {
        try {
            schedulerService.pauseJob(jobName, groupName);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Job paused successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (SchedulerException e) {
            log.error("Error pausing scheduled job", e);
            return createErrorResponse("Failed to pause job: " + e.getMessage(), 
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Resume a paused job
     */
    @PostMapping("/schedule/resume")
    public ResponseEntity<Map<String, Object>> resumeScheduledJob(
            @RequestParam String jobName,
            @RequestParam String groupName) {
        try {
            schedulerService.resumeJob(jobName, groupName);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Job resumed successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (SchedulerException e) {
            log.error("Error resuming scheduled job", e);
            return createErrorResponse("Failed to resume job: " + e.getMessage(), 
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private ResponseEntity<Map<String, Object>> createErrorResponse(
            String message, HttpStatus status) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(status).body(response);
    }
}
