package com.jasper.report.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.jasper.report.repository.ReportTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Service for compiling and caching JasperReports
 * Handles Base64 decoding and report caching
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportCompilationService {

    private final ReportTemplateRepository templateRepository;

    // Guava Cache for compiled reports
    private final Cache<String, JasperReport> reportCache = CacheBuilder.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(24, TimeUnit.HOURS)
            .recordStats()
            .build();

    /**
     * Get compiled report from cache or compile if not cached
     * JRXML is stored as Base64 string and must be decoded before compilation
     *
//     * @param templateCode the template code
     * @return compiled JasperReport
     */

    private JasperReport compileFromResources() {
        try (InputStream inputStream = getClass()
                .getClassLoader()
                .getResourceAsStream("Cherry.jrxml")) {

            if (inputStream == null) {
                throw new RuntimeException("Cherry.jrxml not found in resources folder");
            }

            JasperReport jasperReport = JasperCompileManager.compileReport(inputStream);

            System.out.println("✅ Successfully compiled Cherry.jrxml");
            return jasperReport;

        } catch (JRException e) {
            throw new RuntimeException("JRXML compilation failed: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("Unexpected error while compiling JRXML", e);
        }
    }

    public JasperReport getCompiledReport(String templateCode) {
        try {
            // Try to get from cache
            JasperReport cachedReport = reportCache.getIfPresent(templateCode);
            if (cachedReport != null) {
                log.debug("Report loaded from cache: {}", templateCode);
                return cachedReport;
            }

            // Not in cache, compile it
            log.info("Compiling report: {}", templateCode);
//            JasperReport jasperReport = compileTemplate(templateCode);
            log.info("Compiling report from resources: {}", templateCode);
            JasperReport jasperReport = compileFromResources();
            // Store in cache
            reportCache.put(templateCode, jasperReport);
            log.info("Report compiled and cached: {}", templateCode);

            return jasperReport;

        } catch (Exception e) {
            log.error("Error compiling report: {}", templateCode, e);
            throw new RuntimeException("Failed to compile report: " + e.getMessage(), e);
        }
    }

    /**
     * Compile JRXML template to JasperReport
     * Handles Base64 decoding of JRXML content
     *
     * @param templateCode the template code
     * @return compiled JasperReport
     */
    private JasperReport compileTemplate(String templateCode) {
        var template = templateRepository
                .findByTemplateCodeAndIsActiveTrue(templateCode)
                .orElseThrow(() ->
                        new RuntimeException("Template not found: " + templateCode));

        String jrxmlBase64 = template.getJrxmlContent();

        if (jrxmlBase64 == null || jrxmlBase64.isBlank()) {
            throw new RuntimeException("JRXML content is empty for template: " + templateCode);
        }

        try {
            // Decode Base64 → byte[]
            byte[] jrxmlBytes = Base64.getDecoder().decode(jrxmlBase64);

            log.debug("Decoded JRXML size: {} bytes for template: {}", jrxmlBytes.length, templateCode);

            // Optional: Debug first few chars
            String preview = new String(jrxmlBytes, StandardCharsets.UTF_8);
            log.trace("JRXML Preview: {}", preview.substring(0, Math.min(200, preview.length())));

            // Compile
            try (InputStream inputStream = new ByteArrayInputStream(jrxmlBytes)) {
                JasperReport jasperReport = JasperCompileManager.compileReport(inputStream);

                log.debug("Successfully compiled template: {}", templateCode);
                return jasperReport;
            }

        } catch (IllegalArgumentException e) {
            log.error("Invalid Base64 for template: {}", templateCode, e);
            throw new RuntimeException("Invalid Base64 JRXML content", e);

        } catch (JRException e) {
            log.error("JRXML compilation failed for template: {}", templateCode, e);
            throw new RuntimeException("Failed to compile report: " + e.getMessage(), e);

        } catch (Exception e) {
            log.error("Unexpected error compiling template: {}", templateCode, e);
            throw new RuntimeException("Unexpected error during report compilation", e);
        }
    }

    /**
     * Invalidate cache for specific template
     *
     * @param templateCode the template code
     */
    public void invalidateCache(String templateCode) {
        reportCache.invalidate(templateCode);
        log.info("Cache invalidated for template: {}", templateCode);
    }

    /**
     * Clear all cached reports
     */
    public void clearCache() {
        reportCache.invalidateAll();
        log.info("All cached reports cleared");
    }

    /**
     * Get cache statistics
     *
     * @return cache stats as string
     */
    public String getCacheStats() {
        return reportCache.stats().toString();
    }
}