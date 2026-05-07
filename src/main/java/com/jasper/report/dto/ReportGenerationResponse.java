package com.jasper.report.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for report generation response
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportGenerationResponse {
    
    private Long executionId;
    
    private String templateCode;
    
    private String exportFormat;
    
    private String status;
    
    private String filePath;
    
    private String downloadUrl;
    
    private Long fileSize;
    
    private Long executionTimeMs;
    
    private String errorMessage;
    
    private LocalDateTime generatedAt;
    
    private String message;
}
