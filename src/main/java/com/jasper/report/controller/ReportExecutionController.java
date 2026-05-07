package com.jasper.report.controller;


import com.jasper.report.entity.ReportExecution;
import com.jasper.report.repository.ReportExecutionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for report execution history
 */
@RestController
@RequestMapping("/reports/executions")
@RequiredArgsConstructor
@Slf4j
public class ReportExecutionController {
    
    private final ReportExecutionRepository executionRepository;
    
    /**
     * Get execution history by template ID
     *
     * @param templateId the template ID
     * @return list of executions
     */
    @GetMapping("/template/{templateId}")
    public ResponseEntity<Map<String, Object>> getExecutionsByTemplate(
            @PathVariable Long templateId) {
        
        log.info("Fetching executions for template: {}", templateId);
        
        try {
            List<ReportExecution> executions = executionRepository.findByTemplateIdOrderByExecutionDateDesc(templateId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", executions.size());
            response.put("data", executions);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching executions", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }
    
    /**
     * Get execution by ID
     *
     * @param executionId the execution ID
     * @return the execution details
     */
    @GetMapping("/{executionId}")
    public ResponseEntity<Map<String, Object>> getExecutionById(
            @PathVariable Long executionId) {
        
        log.info("Fetching execution: {}", executionId);
        
        try {
            ReportExecution execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new RuntimeException("Execution not found: " + executionId));
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", execution);
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Execution not found: {}", executionId);
            return buildErrorResponse(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (Exception e) {
            log.error("Error fetching execution", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }
    
    /**
     * Get executions by status
     *
     * @param status the execution status
     * @return list of executions with specified status
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<Map<String, Object>> getExecutionsByStatus(
            @PathVariable String status) {
        
        log.info("Fetching executions with status: {}", status);
        
        try {
            List<ReportExecution> executions = executionRepository.findByStatus(status);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", executions.size());
            response.put("data", executions);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching executions", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }
    
    /**
     * Get executions within date range
     *
     * @param templateId the template ID
     * @param startDate the start date (ISO format)
     * @param endDate the end date (ISO format)
     * @return list of executions within date range
     */
    @GetMapping("/template/{templateId}/range")
    public ResponseEntity<Map<String, Object>> getExecutionsByDateRange(
            @PathVariable Long templateId,
            @RequestParam String startDate,
            @RequestParam String endDate) {
        
        log.info("Fetching executions for template: {} between {} and {}", 
                 templateId, startDate, endDate);
        
        try {
            LocalDateTime start = LocalDateTime.parse(startDate);
            LocalDateTime end = LocalDateTime.parse(endDate);
            
            List<ReportExecution> executions = executionRepository
                .findExecutionsByDateRange(templateId, start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", executions.size());
            response.put("data", executions);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching executions by date range", e);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }
    
    /**
     * Get execution statistics for template
     *
     * @param templateId the template ID
     * @return execution statistics
     */
    @GetMapping("/template/{templateId}/stats")
    public ResponseEntity<Map<String, Object>> getExecutionStats(
            @PathVariable Long templateId) {
        
        log.info("Fetching execution stats for template: {}", templateId);
        
        try {
            List<ReportExecution> allExecutions = executionRepository.findByTemplateId(templateId);
            Long successfulCount = executionRepository.countSuccessfulExecutions(templateId);
            
            long totalExecutionTime = allExecutions.stream()
                .mapToLong(e -> e.getExecutionTimeMs() != null ? e.getExecutionTimeMs() : 0)
                .sum();
            
            long totalFileSize = allExecutions.stream()
                .mapToLong(e -> e.getFileSize() != null ? e.getFileSize() : 0)
                .sum();
            
            double avgExecutionTime = allExecutions.isEmpty() ? 0 : 
                (double) totalExecutionTime / allExecutions.size();
            
            double successRate = allExecutions.isEmpty() ? 0 : 
                (double) successfulCount / allExecutions.size() * 100;
            
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalExecutions", allExecutions.size());
            stats.put("successfulExecutions", successfulCount);
            stats.put("failedExecutions", allExecutions.size() - successfulCount);
            stats.put("successRate", String.format("%.2f%%", successRate));
            stats.put("totalExecutionTime", totalExecutionTime);
            stats.put("averageExecutionTime", String.format("%.2f ms", avgExecutionTime));
            stats.put("totalFileSize", totalFileSize);
            stats.put("averageFileSize", allExecutions.isEmpty() ? 0 : totalFileSize / allExecutions.size());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", stats);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching execution stats", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }
    
    /**
     * Build error response
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return new ResponseEntity<>(response, status);
    }
}
