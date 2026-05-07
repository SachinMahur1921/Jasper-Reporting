# Project Structure and Architecture

## Complete File Hierarchy

```
jasper-reports-module/
│
├── build.gradle                          # Gradle build configuration with all dependencies
├── Dockerfile                            # Docker container image configuration
├── docker-compose.yml                    # Docker Compose for development environment
├── .gitignore                            # Git ignore rules
│
├── README.md                             # Comprehensive documentation
├── QUICK-START.md                        # Quick start guide
├── API-TESTING-GUIDE.md                  # API testing with cURL examples
├── DEPLOYMENT.md                         # Production deployment guide
│
├── src/main/java/com/reports/
│   │
│   ├── JasperReportsApplication.java     # Spring Boot main application class
│   │
│   ├── config/
│   │   ├── JasperReportsConfig.java      # Spring beans configuration
│   │   └── JasperReportsProperties.java  # YAML properties mapping class
│   │
│   ├── controller/
│   │   ├── ReportGenerationController.java      # REST API for report generation
│   │   ├── ReportTemplateController.java        # REST API for template management
│   │   └── ReportExecutionController.java       # REST API for execution history
│   │
│   ├── service/
│   │   ├── ReportGenerationService.java         # Core report generation logic
│   │   ├── ReportTemplateService.java           # Template CRUD operations
│   │   ├── ReportCompilationService.java        # JRXML compilation and caching
│   │   └── QueryExecutionService.java           # JPQL query execution
│   │
│   ├── entity/
│   │   ├── ReportTemplate.java                  # JPA entity for templates
│   │   └── ReportExecution.java                 # JPA entity for executions
│   │
│   ├── repository/
│   │   ├── ReportTemplateRepository.java        # Spring Data JPA for templates
│   │   └── ReportExecutionRepository.java       # Spring Data JPA for executions
│   │
│   ├── dto/
│   │   ├── ReportTemplateDTO.java               # Template data transfer object
│   │   ├── ReportGenerationRequest.java         # Generation request DTO
│   │   └── ReportGenerationResponse.java        # Generation response DTO
│   │
│   ├── exception/
│   │   └── GlobalExceptionHandler.java          # Global exception handler
│   │
│   └── demo/entity/
│       ├── Customer.java                        # Sample customer entity
│       ├── Invoice.java                         # Sample invoice entity
│       └── Sales.java                           # Sample sales entity
│
├── src/main/resources/
│   ├── application.yml                   # Default application configuration
│   ├── application-dev.yml               # Development profile configuration
│   ├── application-prod.yml              # Production profile configuration
│   └── templates/jrxml/                  # JRXML template files (optional storage)
│
├── src/test/
│   └── java/com/reports/                 # Test classes (to be implemented)
│
├── database/
│   ├── init-script.sql                   # Database initialization script
│   ├── schema.sql                        # Database schema definition
│   └── sample-data.sql                   # Sample data for testing
│
├── docs/
│   ├── ARCHITECTURE.md                   # Architecture documentation
│   ├── API-SPECIFICATION.md              # OpenAPI specification
│   ├── DATABASE-SCHEMA.md                # Database design documentation
│   └── TROUBLESHOOTING.md                # Troubleshooting guide
│
└── scripts/
    ├── backup-database.sh                # Database backup script
    ├── restore-database.sh               # Database restore script
    ├── health-check.sh                   # Application health check
    └── deploy.sh                         # Deployment script
```

## Module Dependencies

### Spring Boot Starters
- `spring-boot-starter-web` - Web application support
- `spring-boot-starter-data-jpa` - JPA/Hibernate support
- `spring-boot-starter-validation` - Bean validation support

### JasperReports
- `jasperreports` - Core JasperReports library
- `jasperreports-functions` - Additional JasperReports functions
- `poi` & `poi-ooxml` - Excel export support

### Database
- `mysql-connector-java` - MySQL driver
- `postgresql` - PostgreSQL driver support
- `h2` - In-memory database for testing

### Other Libraries
- `lombok` - Annotation-based code generation
- `jackson-dataformat-yaml` - YAML parsing
- `guava` - Caching library

## Database Schema

### ReportTemplate Table
```sql
CREATE TABLE report_templates (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_code VARCHAR(100) NOT NULL UNIQUE,
    template_name VARCHAR(255) NOT NULL,
    description TEXT,
    jrxml_content LONGBLOB NOT NULL,
    jpql_query LONGTEXT NOT NULL,
    query_type VARCHAR(50),
    parameters_json JSON,
    export_formats VARCHAR(255),
    is_active BOOLEAN DEFAULT true,
    version INT DEFAULT 1,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_template_code (template_code),
    KEY idx_template_name (template_name),
    KEY idx_is_active (is_active)
);
```

### ReportExecution Table
```sql
CREATE TABLE report_executions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_id BIGINT NOT NULL,
    export_format VARCHAR(50),
    status VARCHAR(50),
    file_path VARCHAR(500),
    file_size BIGINT,
    execution_time_ms BIGINT,
    error_message TEXT,
    parameters_json JSON,
    generated_by VARCHAR(100),
    execution_date TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (template_id) REFERENCES report_templates(id),
    KEY idx_template_id (template_id),
    KEY idx_execution_date (execution_date),
    KEY idx_status (status)
);
```

## API Endpoints Summary

### Template Management
| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `/templates` | Create new template |
| GET | `/templates` | Get all templates |
| GET | `/templates/{id}` | Get template by ID |
| GET | `/templates/code/{code}` | Get template by code |
| GET | `/templates/search/{term}` | Search templates |
| PUT | `/templates/{id}` | Update template |
| DELETE | `/templates/{id}` | Delete template |

### Report Generation
| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `/reports/generate` | Generate report (metadata) |
| POST | `/reports/generate/download` | Generate and download report |

### Execution History
| Method | Endpoint | Purpose |
|--------|----------|---------|
| GET | `/reports/executions/template/{templateId}` | Get executions |
| GET | `/reports/executions/{executionId}` | Get execution details |
| GET | `/reports/executions/status/{status}` | Get by status |
| GET | `/reports/executions/template/{templateId}/range` | Get by date range |
| GET | `/reports/executions/template/{templateId}/stats` | Get statistics |

## Configuration Properties

### Database Configuration
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/reports_db
    username: root
    password: root
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
```

### JasperReports Configuration
```yaml
jasper:
  reports:
    storage-type: database
    cache:
      enabled: true
      max-size: 100
      ttl-minutes: 60
    export:
      pdf:
        enabled: true
      excel:
        enabled: true
      html:
        enabled: true
      csv:
        enabled: true
      xml:
        enabled: true
```

## Export Format Support

| Format | Extension | Media Type | Status |
|--------|-----------|-----------|--------|
| PDF | .pdf | application/pdf | ✓ Supported |
| Excel | .xlsx | application/vnd.openxmlformats-officedocument.spreadsheetml.sheet | ✓ Supported |
| HTML | .html | text/html | ✓ Supported |
| CSV | .csv | text/csv | ✓ Supported |
| XML | .xml | application/xml | ✓ Supported |

## Data Flow Diagram

```
Client Request
    ↓
REST Controller (HTTP)
    ↓
Service Layer
    ├── ReportGenerationService
    ├── ReportTemplateService
    ├── ReportCompilationService
    └── QueryExecutionService
    ↓
Repository Layer (JPA)
    ↓
Database (MySQL)
    ├── Read Templates
    ├── Read Data via JPQL
    └── Write Execution Records
    ↓
JasperReports Engine
    ├── Compile JRXML
    ├── Fill Report
    ├── Export (PDF/Excel/HTML/CSV/XML)
    ↓
File System / Response
```

## Technology Stack

| Component | Technology | Version |
|-----------|-----------|---------|
| Framework | Spring Boot | 3.1.5 |
| Build Tool | Gradle | 7.0+ |
| Language | Java | 17+ |
| Database | MySQL | 8.0+ |
| ORM | Hibernate/JPA | 6.2.7 |
| Report Engine | JasperReports | 6.20.5 |
| Cache | Guava Cache | Latest |
| XML Processing | JAXB | 4.0.3 |
| Logging | SLF4J + Logback | Latest |
| Testing | JUnit 5 | 5.9+ |
| Container | Docker | 20.0+ |
| Orchestration | Docker Compose | 3.8+ |

## Performance Considerations

### Caching Strategy
- JRXML compilation results cached using Guava Cache
- Configurable cache size and TTL
- Automatic cache invalidation on template update

### Database Optimization
- Indexes on frequently queried columns
- Connection pooling with HikariCP
- Batch processing for large datasets

### Query Optimization
- JPQL queries optimized for performance
- Proper use of JPA relationships
- Pagination support for large result sets

## Security Features

- Input validation using Jakarta Bean Validation
- SQL injection prevention through JPA parameterized queries
- CSRF protection at Spring Security level
- Exception handling without exposing sensitive details
- File upload validation and size limits
- HTTPS/TLS support in production

## Scalability Features

- Stateless REST API design
- Database-backed template storage (no filesystem dependencies)
- Horizontal scalability with load balancing
- Asynchronous report generation capability
- Connection pooling and thread pool optimization

## Monitoring and Observability

- Spring Boot Actuator endpoints
- Prometheus metrics export
- Execution history and statistics tracking
- Health check endpoint
- Structured logging with correlation IDs

## Error Handling

- Global exception handler
- Validation error responses
- Detailed error messages in logs
- User-friendly error responses via API
- Transaction rollback on failures

