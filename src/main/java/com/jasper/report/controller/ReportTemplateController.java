package com.jasper.report.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jasper.report.dto.ReportTemplateDTO;
import com.jasper.report.service.ReportTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;


import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.io.IOException;
import java.util.Base64;

/**
 * REST Controller for managing report templates
 * Handles file uploads, template management, and report generation
 */
@RestController
@RequestMapping("/api/v1/templates")
@RequiredArgsConstructor
@Slf4j
public class ReportTemplateController {

    private final ReportTemplateService templateService;

    /**
     * Create a new report template with JRXML file upload
     * Receives JRXML file and converts to Base64 at backend
     *
     * @param templateCode unique template identifier
     * @param templateName display name
     * @param description template description
     * @param jpqlQuery JPQL query to fetch data
     * @param parametersJson JSON array of parameters
     * @param exportFormats comma-separated export formats
     * @return the created template with Base64 encoded JRXML
     */
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<Map<String, Object>> createTemplateWithFile(
            @RequestParam String templateCode,
            @RequestParam String templateName,
            @RequestParam(required = false) String description,
            @RequestParam String jpqlQuery,
            @RequestParam(required = false, defaultValue = "[]") String parametersJson,
            @RequestParam(required = false, defaultValue = "pdf,excel") String exportFormats,
            @RequestParam("file") MultipartFile file) throws JsonProcessingException {

        log.info("Creating template with file upload: {}", templateCode);
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode parametersNode = objectMapper.readTree(parametersJson);
        try {
            // Validate file
            if (file.isEmpty()) {
                return buildErrorResponse(HttpStatus.BAD_REQUEST, "JRXML file is required");
            }

            if (!file.getOriginalFilename().endsWith(".jrxml")) {
                return buildErrorResponse(HttpStatus.BAD_REQUEST, "Only .jrxml files are allowed");
            }

            // Convert file to Base64
            byte[] fileBytes = file.getBytes();
            String jrxmlContent = Base64.getEncoder().encodeToString(fileBytes);

            // Create DTO with Base64 encoded content
            ReportTemplateDTO dto = ReportTemplateDTO.builder()
                    .templateCode(templateCode)
                    .templateName(templateName)
                    .description(description)
                    .jrxmlContent(jrxmlContent)
                    .jpqlQuery(jpqlQuery)
                    .queryType("JPQL")
                    .parametersJson(parametersNode)
                    .exportFormats(exportFormats)
                    .build();

            // Save template
            ReportTemplateDTO createdTemplate = templateService.createTemplate(dto);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Template created successfully with file upload");
            response.put("data", createdTemplate);
            response.put("fileSize", fileBytes.length);
            response.put("fileName", file.getOriginalFilename());

            log.info("Template created successfully: {}", templateCode);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IOException e) {
            log.error("Error reading JRXML file", e);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, "Error reading file: " + e.getMessage());
        } catch (Exception e) {
            log.error("Error creating template", e);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /**
     * Create template with Base64 encoded JRXML content (JSON request)
     *
     * @param dto the report template DTO with Base64 encoded JRXML
     * @return the created template DTO
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createTemplate(
            @Valid @RequestBody ReportTemplateDTO dto) {

        log.info("Creating new template: {}", dto.getTemplateCode());

        try {
            ReportTemplateDTO createdTemplate = templateService.createTemplate(dto);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Template created successfully");
            response.put("data", createdTemplate);

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Error creating template", e);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /**
     * Get all active templates
     *
     * @return list of all active templates
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllTemplates() {
        log.info("Fetching all active templates");

        try {
            List<ReportTemplateDTO> templates = templateService.getAllActiveTemplates();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", templates.size());
            response.put("data", templates);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching templates", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    /**
     * Get template by ID
     *
     * @param id the template ID
     * @return the template DTO
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getTemplateById(
            @PathVariable Long id) {

        log.info("Fetching template by ID: {}", id);

        try {
            ReportTemplateDTO template = templateService.getTemplateById(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", template);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Template not found: {}", id);
            return buildErrorResponse(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (Exception e) {
            log.error("Error fetching template", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    /**
     * Get template by code (used before report generation to validate template)
     *
     * @param code the template code
     * @return the template DTO with decoded JRXML
     */
    @GetMapping("/code/{code}")
    public ResponseEntity<Map<String, Object>> getTemplateByCode(
            @PathVariable String code) {

        log.info("Fetching template by code: {}", code);

        try {
            ReportTemplateDTO template = templateService.getTemplateByCode(code);

            // Validate template
            if (template == null) {
                return buildErrorResponse(HttpStatus.NOT_FOUND, "Template not found: " + code);
            }

            // Validate JRXML is decodable
            validateJrxmlContent(template.getJrxmlContent());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", template);
            response.put("jrxmlValid", true);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Template not found: {}", code);
            return buildErrorResponse(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (Exception e) {
            log.error("Error fetching template", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    /**
     * Download JRXML file for a template
     * Decodes Base64 and returns the original JRXML file
     *
     * @param code the template code
     * @return the JRXML file for download
     */
    @GetMapping("/download/{code}")
    public ResponseEntity<?> downloadJrxml(
            @PathVariable String code) {

        log.info("Downloading JRXML for template: {}", code);

        try {
            ReportTemplateDTO template = templateService.getTemplateByCode(code);

            if (template == null) {
                return buildErrorResponse(HttpStatus.NOT_FOUND, "Template not found: " + code);
            }

            // Decode Base64 to bytes
            byte[] jrxmlBytes = Base64.getDecoder().decode(template.getJrxmlContent());

            // Return as file download
            return ResponseEntity.ok()
                    .header("Content-Disposition", "attachment; filename=\"" + code + ".jrxml\"")
                    .header("Content-Type", "application/xml")
                    .body(jrxmlBytes);

        } catch (IllegalArgumentException e) {
            log.warn("Invalid Base64 content for template: {}", code);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, "Invalid JRXML content encoding");
        } catch (Exception e) {
            log.error("Error downloading JRXML", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    /**
     * Search templates
     *
     * @param searchTerm the search term
     * @return list of matching templates
     */
    @GetMapping("/search/{searchTerm}")
    public ResponseEntity<Map<String, Object>> searchTemplates(
            @PathVariable String searchTerm) {

        log.info("Searching templates with term: {}", searchTerm);

        try {
            List<ReportTemplateDTO> templates = templateService.searchTemplates(searchTerm);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", templates.size());
            response.put("data", templates);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error searching templates", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    /**
     * Update an existing template with optional file upload
     *
     * @param id the template ID
     * @param templateName new template name
     * @param description new description
     * @param jpqlQuery new JPQL query
     * @param parametersJson new parameters
     * @param exportFormats new export formats
     * @param jrxmlFile optional new JRXML file
     * @return the updated template DTO
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateTemplate(
            @PathVariable Long id,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String jpqlQuery,
            @RequestParam(required = false) JsonNode parametersJson,
            @RequestParam(required = false) String exportFormats,
            @RequestParam(required = false) MultipartFile jrxmlFile) {

        log.info("Updating template: {}", id);

        try {
            ReportTemplateDTO dto = new ReportTemplateDTO();
            dto.setId(id);

            if (templateName != null) dto.setTemplateName(templateName);
            if (description != null) dto.setDescription(description);
            if (jpqlQuery != null) dto.setJpqlQuery(jpqlQuery);
            if (parametersJson != null) dto.setParametersJson(parametersJson);
            if (exportFormats != null) dto.setExportFormats(exportFormats);

            // If new JRXML file provided, convert to Base64
            if (jrxmlFile != null && !jrxmlFile.isEmpty()) {
                byte[] fileBytes = jrxmlFile.getBytes();
                String jrxmlContent = Base64.getEncoder().encodeToString(fileBytes);
                dto.setJrxmlContent(jrxmlContent);
                log.info("JRXML file updated for template: {}", id);
            }

            ReportTemplateDTO updatedTemplate = templateService.updateTemplate(id, dto);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Template updated successfully");
            response.put("data", updatedTemplate);

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("Error reading JRXML file", e);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, "Error reading file: " + e.getMessage());
        } catch (RuntimeException e) {
            log.warn("Template not found: {}", id);
            return buildErrorResponse(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (Exception e) {
            log.error("Error updating template", e);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /**
     * Delete a template
     *
     * @param id the template ID
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteTemplate(
            @PathVariable Long id) {

        log.info("Deleting template: {}", id);

        try {
            templateService.deleteTemplate(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Template deleted successfully");

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Template not found: {}", id);
            return buildErrorResponse(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (Exception e) {
            log.error("Error deleting template", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    /**
     * Validate JRXML content (Base64 decoding and basic XML validation)
     *
     * @param base64Content the Base64 encoded JRXML content
     * @throws IllegalArgumentException if content is invalid
     */
    private void validateJrxmlContent(String base64Content) {
        try {
            byte[] decodedBytes = Base64.getDecoder().decode(base64Content);
            String xmlContent = new String(decodedBytes);

            if (!xmlContent.contains("jasperReport")) {
                throw new IllegalArgumentException("Invalid JRXML: missing jasperReport element");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid Base64 or JRXML format: " + e.getMessage());
        }
    }

    /**
     * Build error response
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return new ResponseEntity<>(response, status);
    }
}