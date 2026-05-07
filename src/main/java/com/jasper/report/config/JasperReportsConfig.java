package com.jasper.report.config;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.TimeUnit;

/**
 * Spring Configuration for JasperReports
 */
@Configuration
public class JasperReportsConfig {
    
    /**
     * Configure Guava cache for compiled JasperReports
     */
    @Bean
    @ConditionalOnProperty(name = "jasper.reports.cache.enabled", havingValue = "true", matchIfMissing = true)
    public Cache<String, JasperReport> reportCache(JasperReportsProperties properties) {
        return CacheBuilder.newBuilder()
            .maximumSize(properties.getCache().getMaxSize())
            .expireAfterWrite(properties.getCache().getTtlMinutes(), TimeUnit.MINUTES)
            .recordStats()
            .build();
    }
    
    /**
     * RestTemplate bean for HTTP operations
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
