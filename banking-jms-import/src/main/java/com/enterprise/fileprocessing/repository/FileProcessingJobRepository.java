package com.enterprise.fileprocessing.repository;

import com.enterprise.fileprocessing.domain.FileProcessingJob;
import com.enterprise.fileprocessing.domain.FileProcessingJob.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FileProcessingJobRepository extends JpaRepository<FileProcessingJob, Long> {
    
    List<FileProcessingJob> findByStatus(JobStatus status);
    
    List<FileProcessingJob> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    
    List<FileProcessingJob> findByCreatedByOrderByCreatedAtDesc(String createdBy);
    
    @Query("SELECT j FROM FileProcessingJob j WHERE j.status IN :statuses ORDER BY j.createdAt DESC")
    List<FileProcessingJob> findByStatusIn(List<JobStatus> statuses);
    
    @Query("SELECT COUNT(j) FROM FileProcessingJob j WHERE j.status = :status")
    Long countByStatus(JobStatus status);
    
    Optional<FileProcessingJob> findByJmsMessageId(String messageId);
}
