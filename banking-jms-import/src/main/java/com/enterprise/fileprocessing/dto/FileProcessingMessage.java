package com.enterprise.fileprocessing.dto;

import com.enterprise.fileprocessing.domain.FileProcessingJob.FileType;
import com.enterprise.fileprocessing.domain.FileProcessingJob.ProcessingType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO for JMS message containing file processing request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileProcessingMessage implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long jobId;
    private String fileName;
    private String filePath;
    private FileType fileType;
    private ProcessingType processingType;
    private String createdBy;
    private Integer chunkSize;
}
