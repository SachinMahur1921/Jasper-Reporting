package com.jasper.report.entity;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity for storing JasperReports templates
 *
 * IMPORTANT: parametersJson uses:
 * - Import: com.fasterxml.jackson.databind.JsonNode (for Hibernate JSONB mapping)
 * - Annotation: @JdbcTypeCode(SqlTypes.JSON) (for proper JSONB storage)
 *
 * When saving: Cast from org.springframework.data.util.JsonNode to com.fasterxml.jackson.databind.JsonNode
 * When reading: Directly use com.fasterxml.jackson.databind.JsonNode
 */
@Entity
@Table(name = "report_templates", indexes = {
        @Index(name = "idx_template_code", columnList = "template_code", unique = true),
        @Index(name = "idx_is_active", columnList = "is_active"),
        @Index(name = "idx_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_code", nullable = false, unique = true, length = 100)
    private String templateCode;

    @Column(name = "template_name", nullable = false, length = 255)
    private String templateName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Lob
    @Column(name = "jrxml_content", columnDefinition = "TEXT", nullable = false)
    private String jrxmlContent;

    @Column(name = "jpql_query", columnDefinition = "TEXT", nullable = false)
    private String jpqlQuery;

    @Column(name = "query_type", length = 50)
    private String queryType; // JPQL, SQL, NATIVE

    /**
     * Parameters stored as JSONB in PostgreSQL
     * Uses com.fasterxml.jackson.databind.JsonNode for Hibernate mapping
     * Must use @JdbcTypeCode(SqlTypes.JSON) for proper JSONB handling
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters_json", columnDefinition = "jsonb")
    private JsonNode parametersJson;

    @Column(name = "export_formats", length = 255)
    private String exportFormats; // pdf,excel,csv,html,xml

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "version_num")
    @Version
    private Long version;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        isActive = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}