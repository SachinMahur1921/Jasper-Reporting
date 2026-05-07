# JasperReports API Testing Guide

This guide provides cURL examples for testing all REST APIs.

## Prerequisites

- Application running on `http://localhost:8080`
- MySQL database configured and populated with sample data
- JasperReports JRXML templates stored in database

## Base URL
```
http://localhost:8080/api/v1
```

## 1. Template Management APIs

### 1.1 Create New Template

Create a new report template with JRXML content.

```bash
curl -X POST http://localhost:8080/api/v1/templates \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "templateName": "Invoice Report",
    "description": "Generate invoice reports with customer details",
    "jrxmlContent": "<?xml version=\"1.0\"?>...",
    "jpqlQuery": "SELECT i FROM Invoice i WHERE i.status = :status ORDER BY i.createdDate DESC",
    "queryType": "JPQL",
    "parametersJson": "[{\"name\":\"status\",\"type\":\"String\"}]",
    "exportFormats": "pdf,excel,html,csv"
  }'
```

### 1.2 Get All Active Templates

Retrieve all active report templates.

```bash
curl -X GET http://localhost:8080/api/v1/templates \
  -H "Content-Type: application/json"
```

Response:
```json
{
  "success": true,
  "count": 3,
  "data": [
    {
      "id": 1,
      "templateCode": "INVOICE_REPORT",
      "templateName": "Invoice Report",
      "description": "Generate invoice reports",
      "exportFormats": "pdf,excel,html,csv",
      "isActive": true,
      "version": 1,
      "createdAt": "2024-03-18T10:00:00",
      "updatedAt": "2024-03-18T10:00:00"
    }
  ]
}
```

### 1.3 Get Template by ID

Retrieve a specific template by its ID.

```bash
curl -X GET http://localhost:8080/api/v1/templates/1 \
  -H "Content-Type: application/json"
```

### 1.4 Get Template by Code

Retrieve a template by its template code.

```bash
curl -X GET http://localhost:8080/api/v1/templates/code/INVOICE_REPORT \
  -H "Content-Type: application/json"
```

### 1.5 Search Templates

Search templates by name or description.

```bash
curl -X GET http://localhost:8080/api/v1/templates/search/Invoice \
  -H "Content-Type: application/json"
```

### 1.6 Update Template

Update an existing template.

```bash
curl -X PUT http://localhost:8080/api/v1/templates/1 \
  -H "Content-Type: application/json" \
  -d '{
    "templateName": "Updated Invoice Report",
    "description": "Updated invoice report template",
    "exportFormats": "pdf,excel,html,csv,xml"
  }'
```

### 1.7 Delete Template

Soft delete a template (marks as inactive).

```bash
curl -X DELETE http://localhost:8080/api/v1/templates/1 \
  -H "Content-Type: application/json"
```

## 2. Report Generation APIs

### 2.1 Generate Report (with metadata response)

Generate a report and receive metadata response.

```bash
curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "pdf",
    "parameters": {
      "status": "PAID"
    },
    "fileName": "paid_invoices_2024",
    "download": false
  }'
```

Response:
```json
{
  "executionId": 1,
  "templateCode": "INVOICE_REPORT",
  "exportFormat": "pdf",
  "status": "SUCCESS",
  "filePath": "/reports/output/paid_invoices_2024.pdf",
  "downloadUrl": "/api/v1/reports/download/1",
  "fileSize": 102400,
  "executionTimeMs": 1500,
  "generatedAt": "2024-03-18T10:30:00",
  "message": "Report generated successfully"
}
```

### 2.2 Generate Report with Multiple Parameters

Generate report with multiple query parameters.

```bash
curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "SALES_REPORT",
    "exportFormat": "excel",
    "parameters": {
      "startDate": "2024-01-01",
      "endDate": "2024-03-31",
      "region": "North"
    },
    "fileName": "sales_report_q1_2024"
  }'
```

### 2.3 Generate and Download Report

Generate a report and get file content directly in response (for download).

```bash
curl -X POST http://localhost:8080/api/v1/reports/generate/download \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "pdf",
    "parameters": {
      "status": "PAID"
    },
    "fileName": "invoice_report"
  }' \
  --output invoice_report.pdf
```

### 2.4 Generate Report in Different Formats

#### Generate as Excel
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate/download \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "excel",
    "parameters": {
      "status": "PENDING"
    }
  }' \
  --output invoice_report.xlsx
```

#### Generate as HTML
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate/download \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "html",
    "parameters": {
      "status": "PENDING"
    }
  }' \
  --output invoice_report.html
```

#### Generate as CSV
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate/download \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "CUSTOMER_SUMMARY",
    "exportFormat": "csv",
    "parameters": {}
  }' \
  --output customer_summary.csv
```

#### Generate as XML
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate/download \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "xml",
    "parameters": {
      "status": "OVERDUE"
    }
  }' \
  --output invoice_report.xml
```

## 3. Execution History APIs

### 3.1 Get Executions by Template

Retrieve all executions for a specific template.

```bash
curl -X GET http://localhost:8080/api/v1/reports/executions/template/1 \
  -H "Content-Type: application/json"
```

Response:
```json
{
  "success": true,
  "count": 5,
  "data": [
    {
      "id": 1,
      "templateId": 1,
      "exportFormat": "pdf",
      "status": "SUCCESS",
      "filePath": "/reports/output/invoice_1234.pdf",
      "fileSize": 102400,
      "executionTimeMs": 1500,
      "executionDate": "2024-03-18T10:30:00"
    }
  ]
}
```

### 3.2 Get Execution by ID

Retrieve details of a specific execution.

```bash
curl -X GET http://localhost:8080/api/v1/reports/executions/1 \
  -H "Content-Type: application/json"
```

### 3.3 Get Executions by Status

Get all executions with a specific status.

```bash
# Get all successful executions
curl -X GET http://localhost:8080/api/v1/reports/executions/status/SUCCESS \
  -H "Content-Type: application/json"

# Get all failed executions
curl -X GET http://localhost:8080/api/v1/reports/executions/status/FAILED \
  -H "Content-Type: application/json"

# Get all in-progress executions
curl -X GET http://localhost:8080/api/v1/reports/executions/status/IN_PROGRESS \
  -H "Content-Type: application/json"
```

### 3.4 Get Executions by Date Range

Retrieve executions within a date range.

```bash
curl -X GET "http://localhost:8080/api/v1/reports/executions/template/1/range?startDate=2024-03-01T00:00:00&endDate=2024-03-31T23:59:59" \
  -H "Content-Type: application/json"
```

### 3.5 Get Execution Statistics

Get comprehensive statistics for a template.

```bash
curl -X GET http://localhost:8080/api/v1/reports/executions/template/1/stats \
  -H "Content-Type: application/json"
```

Response:
```json
{
  "success": true,
  "data": {
    "totalExecutions": 100,
    "successfulExecutions": 95,
    "failedExecutions": 5,
    "successRate": "95.00%",
    "totalExecutionTime": 150000,
    "averageExecutionTime": "1500.00 ms",
    "totalFileSize": 10240000,
    "averageFileSize": 102400
  }
}
```

## 4. JPQL Query Examples for Testing

### 4.1 Simple Status Filter
```jpql
SELECT i FROM Invoice i WHERE i.status = :status ORDER BY i.createdDate DESC
```

Parameters:
```json
{
  "status": "PAID"
}
```

### 4.2 Date Range Filter
```jpql
SELECT i FROM Invoice i 
WHERE i.createdDate BETWEEN :startDate AND :endDate 
ORDER BY i.createdDate DESC
```

Parameters:
```json
{
  "startDate": "2024-01-01",
  "endDate": "2024-03-31"
}
```

### 4.3 Multiple Conditions
```jpql
SELECT i FROM Invoice i 
WHERE i.status = :status 
AND i.amount > :minAmount 
ORDER BY i.amount DESC
```

Parameters:
```json
{
  "status": "PENDING",
  "minAmount": 5000.00
}
```

### 4.4 Join Query
```jpql
SELECT i FROM Invoice i 
JOIN i.customer c 
WHERE c.country = :country 
ORDER BY i.amount DESC
```

Parameters:
```json
{
  "country": "India"
}
```

### 4.5 Aggregation Query
```jpql
SELECT c.name, COUNT(i.id) as invoiceCount, SUM(i.amount) as totalAmount 
FROM Invoice i 
JOIN i.customer c 
GROUP BY c.id, c.name 
ORDER BY totalAmount DESC
```

Parameters:
```json
{}
```

## 5. Complete Workflow Example

### Step 1: Create Template
```bash
curl -X POST http://localhost:8080/api/v1/templates \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "SAMPLE_REPORT",
    "templateName": "Sample Report",
    "jrxmlContent": "<?xml version=\"1.0\"?>...",
    "jpqlQuery": "SELECT i FROM Invoice i WHERE i.status = :status",
    "exportFormats": "pdf,excel"
  }'
```

### Step 2: Generate Report
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "SAMPLE_REPORT",
    "exportFormat": "pdf",
    "parameters": {
      "status": "PAID"
    }
  }'
```

### Step 3: Check Execution Status
```bash
curl -X GET http://localhost:8080/api/v1/reports/executions/1 \
  -H "Content-Type: application/json"
```

### Step 4: Get Statistics
```bash
curl -X GET http://localhost:8080/api/v1/reports/executions/template/1/stats \
  -H "Content-Type: application/json"
```

## 6. Error Handling Examples

### Missing Required Field
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "exportFormat": "pdf"
  }'
```

Response:
```json
{
  "success": false,
  "timestamp": "2024-03-18T10:30:00",
  "status": 400,
  "message": "Validation failed",
  "errors": {
    "templateCode": "Template code is required"
  }
}
```

### Invalid Export Format
```bash
curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "doc"
  }'
```

Response:
```json
{
  "success": false,
  "timestamp": "2024-03-18T10:30:00",
  "status": 400,
  "message": "Validation failed",
  "errors": {
    "exportFormat": "Export format must be one of: pdf, excel, html, csv, xml"
  }
}
```

### Template Not Found
```bash
curl -X GET http://localhost:8080/api/v1/templates/code/NONEXISTENT \
  -H "Content-Type: application/json"
```

Response:
```json
{
  "success": false,
  "timestamp": "2024-03-18T10:30:00",
  "status": 404,
  "message": "Template not found: NONEXISTENT"
}
```

## 7. Advanced Testing Scenarios

### Scenario 1: Batch Report Generation
```bash
# Generate multiple reports in sequence
for i in 1 2 3 4 5; do
  curl -X POST http://localhost:8080/api/v1/reports/generate/download \
    -H "Content-Type: application/json" \
    -d "{
      \"templateCode\": \"INVOICE_REPORT\",
      \"exportFormat\": \"pdf\",
      \"parameters\": {
        \"status\": \"PAID\"
      }
    }" \
    --output "invoice_report_$i.pdf"
done
```

### Scenario 2: Performance Testing
```bash
# Measure report generation time
time curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "INVOICE_REPORT",
    "exportFormat": "pdf",
    "parameters": {
      "status": "PAID"
    }
  }'
```

### Scenario 3: Stress Testing with Large Dataset
```bash
# Generate report with large date range
curl -X POST http://localhost:8080/api/v1/reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "templateCode": "SALES_REPORT",
    "exportFormat": "excel",
    "parameters": {
      "startDate": "2020-01-01",
      "endDate": "2024-12-31",
      "region": "North"
    }
  }'
```

## Tips for Testing

1. **Use Postman**: Import cURL commands as requests for GUI-based testing
2. **Enable Logging**: Set `logging.level.com.reports=DEBUG` for detailed logs
3. **Monitor Database**: Use database tools to verify data insertion and query execution
4. **Check File System**: Verify exported files in `/reports/output` directory
5. **Performance Profiling**: Monitor execution time metrics in statistics endpoints

