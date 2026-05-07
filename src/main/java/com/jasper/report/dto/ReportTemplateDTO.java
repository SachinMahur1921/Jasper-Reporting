package com.jasper.report.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import lombok.*;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * DTO for Report Template
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
@Builder
public class ReportTemplateDTO {
    
    private Long id;
    
    @NotBlank(message = "Template code is required")
    private String templateCode;

    
    @NotBlank(message = "Template name is required")
    private String templateName;
    
    private String description;
    
    @NotBlank(message = "JRXML content is required")
    private String jrxmlContent;
    
    @NotBlank(message = "JPQL query is required")
    private String jpqlQuery;
    
    private String queryType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters_json", columnDefinition = "jsonb")
    private JsonNode parametersJson;
    
    private String exportFormats;
    
    private Boolean isActive;
    
    private Long version;
    
    private String createdBy;
    
    private LocalDateTime createdAt;
    
    private String updatedBy;
    
    private LocalDateTime updatedAt;
}
