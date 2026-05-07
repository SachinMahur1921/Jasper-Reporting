package com.jasper.report.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuration properties for JasperReports
 */
@Component
@ConfigurationProperties(prefix = "jasper.reports")
@Data
public class JasperReportsProperties {
    
    private String storageType = "database"; // database or file
    
    private String templatePath = "/templates/jrxml";
    
    private String fontPath = "/fonts";
    
    private Cache cache = new Cache();
    
    private Export export = new Export();
    
    private Defaults defaults = new Defaults();
    
    @Data
    public static class Cache {
        private Boolean enabled = true;
        private Integer maxSize = 100;
        private Integer ttlMinutes = 60;
    }
    
    @Data
    public static class Export {
        private Pdf pdf = new Pdf();
        private Excel excel = new Excel();
        private Html html = new Html();
        private Csv csv = new Csv();
        private Xml xml = new Xml();
        
        @Data
        public static class Pdf {
            private Boolean enabled = true;
            private String fontName = "DejaVu Sans";
        }
        
        @Data
        public static class Excel {
            private Boolean enabled = true;
            private Boolean createCustomPalette = false;
        }
        
        @Data
        public static class Html {
            private Boolean enabled = true;
            private Boolean ignorePagination = false;
        }
        
        @Data
        public static class Csv {
            private Boolean enabled = true;
            private String fieldDelimiter = ",";
        }
        
        @Data
        public static class Xml {
            private Boolean enabled = true;
        }
    }
    
    @Data
    public static class Defaults {
        private String timezone = "Asia/Kolkata";
        private String locale = "en_IN";
        private String pageSize = "A4";
        private String orientation = "PORTRAIT";
        private Margins margins = new Margins();
        
        @Data
        public static class Margins {
            private Integer top = 20;
            private Integer bottom = 20;
            private Integer left = 20;
            private Integer right = 20;
        }
    }
}
