package com.jasper.report.controller;


import com.jasper.report.dto.ReportGenerationRequest;
import com.jasper.report.dto.ReportGenerationResponse;

import com.jasper.report.service.ReportGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * REST Controller for report generation
 */
@RestController
@RequestMapping("/reports/generate")
@RequiredArgsConstructor
@Slf4j
public class ReportGenerationController {
    
    private final ReportGenerationService reportGenerationService;
    
    /**
     * Generate report and return response
     *
     * @param request the report generation request
     * @return the report generation response
     */
    @PostMapping
    public ResponseEntity<ReportGenerationResponse> generateReport(
            @Valid @RequestBody ReportGenerationRequest request) {
        
        log.info("Generating report - Template: {}, Format: {}", 
                 request.getTemplateCode(), request.getExportFormat());
        
        try {
            ReportGenerationResponse response = reportGenerationService.generateReport(request);
            
            if ("SUCCESS".equals(response.getStatus())) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }
        } catch (Exception e) {
            log.error("Error generating report", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ReportGenerationResponse.builder()
                    .status("FAILED")
                    .errorMessage(e.getMessage())
                    .message("Report generation failed: " + e.getMessage())
                    .build());
        }
    }
    
    /**
     * Generate report and download file
     *
     * @param request the report generation request
     * @return the file content for download
     */
    @PostMapping("/download")
    public ResponseEntity<?> generateAndDownloadReport(
            @Valid @RequestBody ReportGenerationRequest request) {
        
        log.info("Generating report for download - Template: {}, Format: {}", 
                 request.getTemplateCode(), request.getExportFormat());
        
        try {
            ReportGenerationResponse response = reportGenerationService.generateReport(request);
            
            if ("SUCCESS".equals(response.getStatus())) {
                byte[] fileContent = Files.readAllBytes(Paths.get(response.getFilePath()));
                
                String mediaType = getMediaType(request.getExportFormat());
                String fileName = (request.getFileName() != null ? request.getFileName() : 
                                  response.getTemplateCode()) + "." + getFileExtension(request.getExportFormat());
                
                return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(mediaType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .body(fileContent);
            } else {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
            }
        } catch (Exception e) {
            log.error("Error generating report for download", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ReportGenerationResponse.builder()
                    .status("FAILED")
                    .errorMessage(e.getMessage())
                    .build());
        }
    }
    
    /**
     * Get file media type based on export format
     *
     * @param format the export format
     * @return the media type
     */
    private String getMediaType(String format) {
        return switch (format.toLowerCase()) {
            case "pdf" -> "application/pdf";
            case "excel" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "html" -> "text/html";
            case "csv" -> "text/csv";
            case "xml" -> "application/xml";
            default -> "application/octet-stream";
        };
    }
    
    /**
     * Get file extension based on format
     *
     * @param format the export format
     * @return the file extension
     */
    private String getFileExtension(String format) {
        return switch (format.toLowerCase()) {
            case "pdf" -> "pdf";
            case "excel" -> "xlsx";
            case "html" -> "html";
            case "csv" -> "csv";
            case "xml" -> "xml";
            default -> "txt";
        };
    }
}
