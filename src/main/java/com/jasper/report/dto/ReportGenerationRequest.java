package com.jasper.report.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.HashMap;
import java.util.Map;

/**
 * DTO for report generation request
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportGenerationRequest {
    
    @NotBlank(message = "Template code is required")
    private String templateCode;
    
    @NotBlank(message = "Export format is required")
    @Pattern(regexp = "pdf|excel|html|csv|xml", 
             message = "Export format must be one of: pdf, excel, html, csv, xml")
    private String exportFormat;
    
    @Builder.Default
    private Map<String, Object> parameters = new HashMap<>();
    
    private String fileName;
    
    private Boolean download = true;
}
