package com.jasper.report.repository;

import com.jasper.report.entity.ReportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for ReportTemplate entity
 */
@Repository
public interface ReportTemplateRepository extends JpaRepository<ReportTemplate, Long> {
    
    Optional<ReportTemplate> findByTemplateCode(String templateCode);
    
    Optional<ReportTemplate> findByTemplateCodeAndIsActiveTrue(String templateCode);
    
    List<ReportTemplate> findByIsActiveTrue();
    
    @Query("SELECT rt FROM ReportTemplate rt WHERE rt.isActive = true ORDER BY rt.templateName ASC")
    List<ReportTemplate> findAllActiveTemplates();
    
    @Query("SELECT rt FROM ReportTemplate rt WHERE rt.templateName LIKE %:searchTerm% AND rt.isActive = true")
    List<ReportTemplate> searchActiveTemplates(@Param("searchTerm") String searchTerm);
}
