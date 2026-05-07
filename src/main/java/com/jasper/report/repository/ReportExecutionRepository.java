package com.jasper.report.repository;


import com.jasper.report.entity.ReportExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for ReportExecution entity
 */
@Repository
public interface ReportExecutionRepository extends JpaRepository<ReportExecution, Long> {
    
    List<ReportExecution> findByTemplateId(Long templateId);
    
    List<ReportExecution> findByTemplateIdOrderByExecutionDateDesc(Long templateId);
    
    @Query("SELECT re FROM ReportExecution re WHERE re.templateId = :templateId " +
           "AND re.executionDate BETWEEN :startDate AND :endDate " +
           "ORDER BY re.executionDate DESC")
    List<ReportExecution> findExecutionsByDateRange(
        @Param("templateId") Long templateId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );
    
    @Query("SELECT re FROM ReportExecution re WHERE re.status = :status ORDER BY re.executionDate DESC")
    List<ReportExecution> findByStatus(@Param("status") String status);
    
    @Query("SELECT COUNT(re) FROM ReportExecution re WHERE re.templateId = :templateId AND re.status = 'SUCCESS'")
    Long countSuccessfulExecutions(@Param("templateId") Long templateId);
}
