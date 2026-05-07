package com.jasper.report.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service for executing JPQL queries
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class QueryExecutionService {
    
    private final EntityManager entityManager;
    
    /**
     * Execute JPQL query with parameters
     *
     * @param jpqlQuery the JPQL query string
     * @param parameters query parameters map
     * @return list of results
     */
    public List<?> executeQuery(String jpqlQuery, Map<String, Object> parameters) {
        try {
            log.debug("Executing JPQL query: {}", jpqlQuery);

            Query query = entityManager.createQuery(jpqlQuery);

            // Extract valid parameter names from query
            Set<String> validParams = query.getParameters()
                    .stream()
                    .map(p -> p.getName())
                    .collect(Collectors.toSet());

            log.debug("Valid query parameters: {}", validParams);

            // Set only valid parameters
            if (parameters != null && !parameters.isEmpty()) {
                for (Map.Entry<String, Object> entry : parameters.entrySet()) {

                    if (validParams.contains(entry.getKey())) {
                        query.setParameter(entry.getKey(), entry.getValue());
                        log.debug("✅ Setting parameter: {} = {}", entry.getKey(), entry.getValue());
                    } else {
                        log.warn("⚠️ Skipping unknown parameter: {}", entry.getKey());
                    }
                }
            }

            List<?> results = query.getResultList();
            log.info("Query executed successfully. Result count: {}", results.size());

            return results;

        } catch (Exception e) {
            log.error("Error executing JPQL query: {}", jpqlQuery, e);
            throw new RuntimeException("Failed to execute query: " + e.getMessage(), e);
        }
    }
    /**
     * Execute native SQL query with parameters
     *
     * @param sqlQuery the native SQL query string
     * @param parameters query parameters map
     * @return list of results
     */
    public List<?> executeSQLQuery(String sqlQuery, Map<String, Object> parameters) {
        try {
            log.debug("Executing Native SQL query: {}", sqlQuery);

            Query query = entityManager.createNativeQuery(sqlQuery);

            // ✅ Extract valid parameters from query
            Set<String> validParams = query.getParameters()
                    .stream()
                    .map(p -> p.getName())
                    .collect(Collectors.toSet());

            log.debug("Valid query parameters: {}", validParams);

            // ✅ Set only valid parameters
            if (parameters != null && !parameters.isEmpty()) {
                for (Map.Entry<String, Object> entry : parameters.entrySet()) {

                    if (validParams.contains(entry.getKey())) {
                        query.setParameter(entry.getKey(), entry.getValue());
                        log.debug("✅ Setting parameter: {} = {}", entry.getKey(), entry.getValue());
                    } else {
                        log.warn("⚠️ Skipping unknown parameter: {}", entry.getKey());
                    }
                }
            }

            List<?> results = query.getResultList();
            log.info("Native SQL query executed successfully. Result count: {}", results.size());

            return results;

        } catch (Exception e) {
            log.error("Error executing Native SQL query: {}", sqlQuery, e);
            throw new RuntimeException("Failed to execute SQL query: " + e.getMessage(), e);
        }
    }
    
    /**
     * Execute query and return count
     *
     * @param jpqlQuery the JPQL query string
     * @param parameters query parameters map
     * @return count result
     */
    public Long executeCountQuery(String jpqlQuery, Map<String, Object> parameters) {
        try {
            log.debug("Executing count JPQL query: {}", jpqlQuery);
            
            Query query = entityManager.createQuery(jpqlQuery);
            
            if (parameters != null && !parameters.isEmpty()) {
                for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                    query.setParameter(entry.getKey(), entry.getValue());
                }
            }
            
            return (Long) query.getSingleResult();
        } catch (Exception e) {
            log.error("Error executing count query: {}", jpqlQuery, e);
            throw new RuntimeException("Failed to execute count query: " + e.getMessage(), e);
        }
    }
}
