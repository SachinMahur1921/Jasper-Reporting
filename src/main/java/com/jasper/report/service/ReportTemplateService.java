package com.jasper.report.service;


import com.jasper.report.dto.ReportTemplateDTO;
import com.jasper.report.entity.ReportTemplate;
import com.jasper.report.repository.ReportTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing report templates
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportTemplateService {
    
    private final ReportTemplateRepository templateRepository;
    private final ReportCompilationService compilationService;
    
    /**
     * Create a new report template
     *
     * @param dto the report template DTO
     * @return the created template DTO
     */
    @Transactional
    public ReportTemplateDTO createTemplate(ReportTemplateDTO dto) {
        try {
            // Check if template with same code already exists
            if (templateRepository.findByTemplateCode(dto.getTemplateCode()).isPresent()) {
                throw new RuntimeException("Template with code '" + dto.getTemplateCode() + "' already exists");
            }

            // Create entity
            ReportTemplate template = ReportTemplate.builder()
                .templateCode(dto.getTemplateCode())
                .templateName(dto.getTemplateName())
                .description(dto.getDescription())
                .jrxmlContent(dto.getJrxmlContent())
                .jpqlQuery(dto.getJpqlQuery())
                .queryType(dto.getQueryType() != null ? dto.getQueryType() : "JPQL")
                .parametersJson(dto.getParametersJson())
                .exportFormats(dto.getExportFormats() != null ? dto.getExportFormats() : "pdf,excel,html")
                .isActive(dto.getIsActive() != null ? dto.getIsActive() : true)
                .version(1L)
                .createdBy("SYSTEM")
                .build();
            
            // Save to database
            template = templateRepository.save(template);
            log.info("Template created: {} (ID: {})", template.getTemplateCode(), template.getId());
            
            return convertToDTO(template);
        } catch (Exception e) {
            log.error("Error creating template", e);
            throw new RuntimeException("Failed to create template: " + e.getMessage(), e);
        }
    }
    
    /**
     * Update an existing report template
     *
     * @param id the template ID
     * @param dto the updated template DTO
     * @return the updated template DTO
     */
    @Transactional
    public ReportTemplateDTO updateTemplate(Long id, ReportTemplateDTO dto) {
        try {
            ReportTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found: " + id));
            
            // Update fields
            if (dto.getTemplateCode() != null && !dto.getTemplateCode().equals(template.getTemplateCode())) {
                if (templateRepository.findByTemplateCode(dto.getTemplateCode()).isPresent()) {
                    throw new RuntimeException("Template code already exists");
                }
                template.setTemplateCode(dto.getTemplateCode());
            }
            
            if (dto.getTemplateName() != null) {
                template.setTemplateName(dto.getTemplateName());
            }
            
            if (dto.getDescription() != null) {
                template.setDescription(dto.getDescription());
            }
            
            if (dto.getJrxmlContent() != null) {

                template.setJrxmlContent(dto.getJrxmlContent());
                // Invalidate cache for this template
                compilationService.invalidateCache(template.getTemplateCode());
            }
            
            if (dto.getJpqlQuery() != null) {
                template.setJpqlQuery(dto.getJpqlQuery());
            }
            
            if (dto.getQueryType() != null) {
                template.setQueryType(dto.getQueryType());
            }
            
            if (dto.getParametersJson() != null) {
                template.setParametersJson(dto.getParametersJson());
            }
            
            if (dto.getExportFormats() != null) {
                template.setExportFormats(dto.getExportFormats());
            }
            
            if (dto.getIsActive() != null) {
                template.setIsActive(dto.getIsActive());
            }
            
            template.setUpdatedBy("SYSTEM");
            template.setVersion(template.getVersion() + 1);
            
            // Save to database
            template = templateRepository.save(template);
            log.info("Template updated: {} (ID: {})", template.getTemplateCode(), template.getId());
            
            return convertToDTO(template);
        } catch (Exception e) {
            log.error("Error updating template: {}", id, e);
            throw new RuntimeException("Failed to update template: " + e.getMessage(), e);
        }
    }
    
    /**
     * Get template by ID
     *
     * @param id the template ID
     * @return the template DTO
     */
    @Transactional(readOnly = true)
    public ReportTemplateDTO getTemplateById(Long id) {
        ReportTemplate template = templateRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Template not found: " + id));
        return convertToDTO(template);
    }
    
    /**
     * Get template by code
     *
     * @param code the template code
     * @return the template DTO
     */
    @Transactional(readOnly = true)
    public ReportTemplateDTO getTemplateByCode(String code) {
        ReportTemplate template = templateRepository.findByTemplateCode(code)
            .orElseThrow(() -> new RuntimeException("Template not found: " + code));
        return convertToDTO(template);
    }
    
    /**
     * Get all active templates
     *
     * @return list of template DTOs
     */
    @Transactional(readOnly = true)
    public List<ReportTemplateDTO> getAllActiveTemplates() {
        return templateRepository.findAllActiveTemplates()
            .stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }
    
    /**
     * Search templates by name
     *
     * @param searchTerm the search term
     * @return list of matching template DTOs
     */
    @Transactional(readOnly = true)
    public List<ReportTemplateDTO> searchTemplates(String searchTerm) {
        return templateRepository.searchActiveTemplates(searchTerm)
            .stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }
    
    /**
     * Delete a template
     *
     * @param id the template ID
     */
    @Transactional
    public void deleteTemplate(Long id) {
        try {
            ReportTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found: " + id));
            
            // Soft delete - mark as inactive
            template.setIsActive(false);
            template.setUpdatedBy("SYSTEM");
            templateRepository.save(template);
            
            // Invalidate cache
            compilationService.invalidateCache(template.getTemplateCode());
            
            log.info("Template deleted: {} (ID: {})", template.getTemplateCode(), template.getId());
        } catch (Exception e) {
            log.error("Error deleting template: {}", id, e);
            throw new RuntimeException("Failed to delete template: " + e.getMessage(), e);
        }
    }
    
    /**
     * Convert ReportTemplate entity to DTO
     *
     * @param template the template entity
     * @return the template DTO
     */
    private ReportTemplateDTO convertToDTO(ReportTemplate template) {
        return ReportTemplateDTO.builder()
            .id(template.getId())
            .templateCode(template.getTemplateCode())
            .templateName(template.getTemplateName())
            .description(template.getDescription())
            .jrxmlContent(template.getJrxmlContent())
            .jpqlQuery(template.getJpqlQuery())
            .queryType(template.getQueryType())
            .parametersJson(template.getParametersJson())
            .exportFormats(template.getExportFormats())
            .isActive(template.getIsActive())
            .version(template.getVersion())
            .createdBy(template.getCreatedBy())
            .createdAt(template.getCreatedAt())
            .updatedBy(template.getUpdatedBy())
            .updatedAt(template.getUpdatedAt())
            .build();
    }
    
    /**
     * Decode base64 encoded string if it's base64, otherwise return as-is
     *
     * @param content the content string
     * @return the decoded bytes
     */
    private byte[] decodeIfBase64(String content) {
        try {
            // Try to decode as base64
            return Base64.getDecoder().decode(content);
        } catch (IllegalArgumentException e) {
            // If not base64, treat as regular string
            return content.getBytes();
        }
    }
}
