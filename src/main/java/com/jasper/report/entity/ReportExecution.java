package com.jasper.report.entity;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.*;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Entity for tracking report execution history
 */
@Entity
@Table(name = "report_executions", indexes = {
        @Index(name = "idx_template_id", columnList = "template_id"),
        @Index(name = "idx_execution_date", columnList = "execution_date"),
        @Index(name = "idx_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_id", nullable = false)
    private Long templateId;

    @Column(name = "export_format", nullable = false, length = 50)
    private String exportFormat;

    @Column(name = "status", nullable = false, length = 50)
    private String status; // SUCCESS, FAILED, IN_PROGRESS

    @Column(name = "file_path", columnDefinition = "TEXT")
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "execution_time_ms")
    private Long executionTimeMs;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;


    @JdbcTypeCode(SqlTypes.JSON)   // ✅ THIS IS REQUIRED
    @Column(name = "parameters_json", columnDefinition = "jsonb")
    private JsonNode parametersJson;

    @Column(name = "generated_by", length = 100)
    private String generatedBy;

    @Column(name = "execution_date", nullable = false)
    private LocalDateTime executionDate;

    @PrePersist
    protected void onCreate() {
        executionDate = LocalDateTime.now();
    }
}