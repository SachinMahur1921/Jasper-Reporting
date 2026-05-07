package com.jasper.report.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jasper.report.dto.ReportGenerationRequest;
import com.jasper.report.dto.ReportGenerationResponse;
import com.jasper.report.entity.ReportExecution;
import com.jasper.report.entity.ReportTemplate;
import com.jasper.report.repository.ReportExecutionRepository;
import com.jasper.report.repository.ReportTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.export.*;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.*;
import net.sf.jasperreports.pdf.JRPdfExporter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Service for generating reports in multiple formats
 * Handles Base64 decoding, template validation, and report generation
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportGenerationService {

    private final ReportTemplateRepository templateRepository;
    private final ReportExecutionRepository executionRepository;
    private final ReportCompilationService compilationService;
    private final QueryExecutionService queryExecutionService;


    @Value("${jasper.reports.output-dir:reports/output}")
    private String outputDirectory;

    /**
     * Generate report with validation and Base64 decoding
     *
     * @param request the report generation request with template code
     * @return report generation response
     */
    @Transactional
    public ReportGenerationResponse generateReport(ReportGenerationRequest request) {
        long startTime = System.currentTimeMillis();
        ReportExecution execution = null;

        try {
            log.info("Starting report generation for template: {}, format: {}",
                    request.getTemplateCode(), request.getExportFormat());

            // Step 1: Validate and fetch template
            ReportTemplate template = fetchTemplate(request.getTemplateCode());

            // Step 2: Validate JRXML content (Base64 decode and check)
            validateAndDecodeJrxml(template);

            // Step 3: Create execution record with JsonNode parameters
            execution = createExecutionRecord(template, request);

            // Step 4: Compile report (from Base64 decoded JRXML)
            JasperReport jasperReport = compilationService.getCompiledReport(request.getTemplateCode());

            // Step 5: Prepare parameters
            Map<String, Object> parameters = prepareParameters(template, request);

            // Step 6: Execute query and get data
//            List<?> queryResults = queryExecutionService.executeQuery(template.getJpqlQuery(), parameters);List<?> queryResults = queryExecutionService.executeQuery(...);


            List<?> rawResults = queryExecutionService.executeSQLQuery(
                    template.getJpqlQuery(),
                    parameters
            );

            List<String> columns = extractColumns(template.getJpqlQuery());

            Collection<Map<String, ?>> data =
                    convertToMapList(rawResults, columns);

            JRDataSource dataSource = new JRMapCollectionDataSource(data);

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport,
                    parameters,
                    dataSource
            );

            // Step 8: Export to specified format
            ByteArrayOutputStream outputStream = exportToFormat(jasperPrint, request.getExportFormat());

            // Step 9: Save file
            byte[] fileContent = outputStream.toByteArray();
            String fileName = generateFileName(request, template);
            String filePath = saveReportFile(fileContent, fileName, request.getExportFormat());

            // Step 10: Update execution record with success
            long executionTime = System.currentTimeMillis() - startTime;
            return completeExecutionSuccess(execution, request, filePath, fileContent, executionTime);

        } catch (Exception e) {
            log.error("Error generating report for template: {}", request.getTemplateCode(), e);
            completeExecutionFailure(execution, startTime, e);
            return buildFailureResponse(e);
        }
    }

    /**
     * Fetch and validate report template
     *
     * @param templateCode the template code
     * @return the report template
     * @throws RuntimeException if template not found
     */
    private ReportTemplate fetchTemplate(String templateCode) {
        return templateRepository.findByTemplateCodeAndIsActiveTrue(templateCode)
                .orElseThrow(() -> {
                    log.error("Template not found: {}", templateCode);
                    return new RuntimeException("Template not found: " + templateCode);
                });
    }

    /**
     * Validate and decode JRXML Base64 content
     *
     * @param template the report template
     * @throws IllegalArgumentException if JRXML is invalid
     */
    private void validateAndDecodeJrxml(ReportTemplate template) {
        try {
            // JRXML is stored as Base64 string
            String jrxmlBase64 = template.getJrxmlContent();

            if (jrxmlBase64 == null || jrxmlBase64.isEmpty()) {
                throw new IllegalArgumentException("JRXML content is empty");
            }

            byte[] decodedBytes = Base64.getDecoder().decode(jrxmlBase64);
            String xmlContent = new String(decodedBytes);

            // Validate XML structure
            if (!xmlContent.contains("jasperReport")) {
                throw new IllegalArgumentException("Invalid JRXML: missing jasperReport element");
            }

            if (!xmlContent.contains("xmlns")) {
                throw new IllegalArgumentException("Invalid JRXML: missing xmlns namespace declaration");
            }

            log.debug("JRXML validation successful for template: {}", template.getTemplateCode());

        } catch (IllegalArgumentException e) {
            log.error("Invalid JRXML Base64 content for template: {}", template.getTemplateCode(), e);
            throw new IllegalArgumentException("Invalid JRXML content: " + e.getMessage());
        }
    }

    /**
     * Create and save execution record
     * Converts request parameters to JsonNode for JSONB storage
     *
     * @param template the report template
     * @param request the report generation request
     * @return the created execution record
     */
    private ReportExecution createExecutionRecord(ReportTemplate template, ReportGenerationRequest request) {
        try {
            // Convert Map<String, Object> to JsonNode for JSONB storage
            JsonNode parametersJsonNode = null;
            ObjectMapper objectMapper = new ObjectMapper();
            if (request.getParameters() != null && !request.getParameters().isEmpty()) {
                parametersJsonNode = objectMapper.valueToTree(request.getParameters());
            }

            ReportExecution execution = ReportExecution.builder()
                    .templateId(template.getId())
                    .exportFormat(request.getExportFormat())
                    .status("IN_PROGRESS")
                    .generatedBy("SYSTEM")
                    .parametersJson(parametersJsonNode)  // JsonNode, not String
                    .executionDate(LocalDateTime.now())
                    .build();

            return executionRepository.save(execution);
        } catch (Exception e) {
            log.error("Error creating execution record", e);
            throw new RuntimeException("Failed to create execution record: " + e.getMessage(), e);
        }
    }

    /**
     * Prepare parameters for report generation
     *
     * @param template the report template
     * @param request the report generation request
     * @return map of parameters
     */
    private Map<String, Object> prepareParameters(ReportTemplate template, ReportGenerationRequest request) {
        Map<String, Object> parameters = new HashMap<>();

        // Add request parameters
        if (request.getParameters() != null) {
            parameters.putAll(request.getParameters());
        }

        // Add default parameters
        parameters.put("ReportTitle", template.getTemplateName());
        parameters.put("ReportDate", LocalDateTime.now());
        parameters.put("TemplateCode", template.getTemplateCode());

        return parameters;
    }

    /**
     * Export JasperPrint to specified format
     *
     * @param jasperPrint the jasper print object
     * @param format the export format (pdf, excel, html, csv, xml)
     * @return ByteArrayOutputStream with exported content
     * @throws JRException if export fails
     * @throws IOException if IO operation fails
     */
    private ByteArrayOutputStream exportToFormat(JasperPrint jasperPrint, String format) throws JRException, IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        switch (format.toLowerCase()) {
            case "pdf" -> exportToPdf(jasperPrint, outputStream);
            case "excel" -> exportToExcel(jasperPrint, outputStream);
            case "html" -> exportToHtml(jasperPrint, outputStream);
            case "csv" -> exportToCsv(jasperPrint, outputStream);
            case "xml" -> exportToXml(jasperPrint, outputStream);
            default -> throw new IllegalArgumentException("Unsupported export format: " + format);
        }

        log.debug("Report exported to format: {}", format);
        return outputStream;
    }

    /**
     * Export to PDF format
     */
    private void exportToPdf(JasperPrint jasperPrint, ByteArrayOutputStream outputStream) throws JRException {
        JRPdfExporter exporter = new JRPdfExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));
        exporter.exportReport();
    }

    /**
     * Export to Excel format
     */
    private void exportToExcel(JasperPrint jasperPrint, ByteArrayOutputStream outputStream) throws JRException {
        JRXlsxExporter exporter = new JRXlsxExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));
        exporter.exportReport();
    }

    /**
     * Export to HTML format
     */
    private void exportToHtml(JasperPrint jasperPrint, ByteArrayOutputStream outputStream) throws JRException, IOException {
        HtmlExporter exporter = new HtmlExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));

        StringWriter stringWriter = new StringWriter();
        SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput(stringWriter);
        exporter.setExporterOutput(output);
        exporter.exportReport();

        outputStream.write(stringWriter.toString().getBytes());
    }

    /**
     * Export to CSV format
     */
    private void exportToCsv(JasperPrint jasperPrint, ByteArrayOutputStream outputStream) throws JRException, IOException {
        JRCsvExporter exporter = new JRCsvExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));

        StringWriter stringWriter = new StringWriter();
        SimpleWriterExporterOutput output = new SimpleWriterExporterOutput(stringWriter);
        exporter.setExporterOutput(output);
        exporter.exportReport();

        outputStream.write(stringWriter.toString().getBytes());
    }

    /**
     * Export to XML format
     */
    private void exportToXml(JasperPrint jasperPrint, ByteArrayOutputStream outputStream) throws JRException, IOException {
        JRXmlExporter exporter = new JRXmlExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));

        StringWriter stringWriter = new StringWriter();
        SimpleXmlExporterOutput output = new SimpleXmlExporterOutput(stringWriter);
        exporter.setExporterOutput(output);
        exporter.exportReport();

        outputStream.write(stringWriter.toString().getBytes());
    }

    /**
     * Generate file name for report
     *
     * @param request the report generation request
     * @param template the report template
     * @return generated file name
     */
    private String generateFileName(ReportGenerationRequest request, ReportTemplate template) {
        if (request.getFileName() != null && !request.getFileName().isEmpty()) {
            return request.getFileName();
        }
        return template.getTemplateCode() + "_" + System.currentTimeMillis();
    }

    /**
     * Save report file to disk
     *
     * @param content the file content
     * @param fileName the file name
     * @param format the export format
     * @return the file path
     * @throws IOException if file write fails
     */
    private String saveReportFile(byte[] content, String fileName, String format) throws IOException {
        // Create output directory if not exists
        File outputDir = new File(outputDirectory);
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new IOException("Failed to create output directory: " + outputDirectory);
        }

        String fileExtension = getFileExtension(format);
        String fullFileName = fileName + "." + fileExtension;
        String filePath = Paths.get(outputDirectory, fullFileName).toString();

        try {
            Files.write(Paths.get(filePath), content);
            log.info("Report file saved: {}", filePath);
            return filePath;
        } catch (IOException e) {
            log.error("Failed to save report file: {}", filePath, e);
            throw e;
        }
    }

    /**
     * Get file extension based on format
     *
     * @param format the export format
     * @return the file extension
     */
    private String getFileExtension(String format) {
        return switch (format.toLowerCase()) {
            case "pdf" -> "pdf";
            case "excel" -> "xlsx";
            case "html" -> "html";
            case "csv" -> "csv";
            case "xml" -> "xml";
            default -> "txt";
        };
    }

    /**
     * Complete execution record with success status
     *
     * @param execution the execution record
     * @param request the report generation request
     * @param filePath the saved file path
     * @param fileContent the file content
     * @param executionTime the execution time in milliseconds
     * @return success response
     */
    private ReportGenerationResponse completeExecutionSuccess(
            ReportExecution execution,
            ReportGenerationRequest request,
            String filePath,
            byte[] fileContent,
            long executionTime) {

        execution.setStatus("SUCCESS");
        execution.setFilePath(filePath);
        execution.setFileSize((long) fileContent.length);
        execution.setExecutionTimeMs(executionTime);
        executionRepository.save(execution);

        log.info("Report generated successfully - Execution ID: {}, Size: {} bytes, Time: {} ms, Format: {}",
                execution.getId(), fileContent.length, executionTime, request.getExportFormat());

        return ReportGenerationResponse.builder()
                .executionId(execution.getId())
                .templateCode(request.getTemplateCode())
                .exportFormat(request.getExportFormat())
                .status("SUCCESS")
                .filePath(filePath)
                .downloadUrl("/api/v1/reports/download/" + execution.getId())
                .fileSize((long) fileContent.length)
                .executionTimeMs(executionTime)
                .generatedAt(LocalDateTime.now())
                .message("Report generated successfully")
                .build();
    }

    /**
     * Complete execution record with failure status
     *
     * @param execution the execution record
     * @param startTime the start time
     * @param exception the exception that occurred
     */
    private void completeExecutionFailure(
            ReportExecution execution,
            long startTime,
            Exception exception) {

        if (execution != null) {
            execution.setStatus("FAILED");
            execution.setErrorMessage(exception.getMessage());
            execution.setExecutionTimeMs(System.currentTimeMillis() - startTime);
            executionRepository.save(execution);
        }
    }

    /**
     * Build failure response
     *
     * @param exception the exception
     * @return failure response
     */
    private ReportGenerationResponse buildFailureResponse(Exception exception) {
        return ReportGenerationResponse.builder()
                .status("FAILED")
                .errorMessage(exception.getMessage())
                .generatedAt(LocalDateTime.now())
                .message("Failed to generate report: " + exception.getMessage())
                .build();
    }

    public List<Map<String, ?>> convertToMapList(List<?> results, List<String> columns) {

        List<Map<String, ?>> data = new ArrayList<>();

        for (Object row : results) {
            Object[] arr = (Object[]) row;

            Map<String, Object> map = new HashMap<>();
            for (int i = 0; i < columns.size(); i++) {
                map.put(columns.get(i), arr[i]);
            }
            data.add(map);
        }

        return data;
    }
    public List<String> extractColumns(String sql) {
        return Arrays.stream(sql.substring(sql.indexOf("SELECT") + 6, sql.indexOf("FROM"))
                        .split(","))
                .map(String::trim)
                .map(col -> col.substring(col.lastIndexOf(" ") + 1)) // alias
                .toList();
    }
}