-- PostgreSQL Database initialization script for JasperReports module
-- Execute this script after creating the database

-- Create schema
CREATE SCHEMA IF NOT EXISTS jasper_reports;
SET search_path TO jasper_reports;

-- ============ Create Tables ============

-- Report Templates Table
CREATE TABLE IF NOT EXISTS report_templates (
                                                id BIGSERIAL PRIMARY KEY,
                                                template_code VARCHAR(100) NOT NULL UNIQUE,
    template_name VARCHAR(255) NOT NULL,
    description TEXT,
    jrxml_content BYTEA NOT NULL,
    jpql_query TEXT NOT NULL,
    query_type VARCHAR(50),
    parameters_json JSONB,
    export_formats VARCHAR(255),
    is_active BOOLEAN DEFAULT true,
    version BIGINT DEFAULT 1,
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_report_templates PRIMARY KEY (id),
    CONSTRAINT uc_template_code UNIQUE (template_code)
    );

-- Report Executions Table
CREATE TABLE IF NOT EXISTS report_executions (
                                                 id BIGSERIAL PRIMARY KEY,
                                                 template_id BIGINT NOT NULL,
                                                 export_format VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    file_path TEXT,
    file_size BIGINT,
    execution_time_ms BIGINT,
    error_message TEXT,
    parameters_json JSONB,
    generated_by VARCHAR(100),
    execution_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_template FOREIGN KEY (template_id) REFERENCES report_templates(id) ON DELETE CASCADE
    );

-- Customer Table
CREATE TABLE IF NOT EXISTS customer (
                                        id BIGSERIAL PRIMARY KEY,
                                        name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(20),
    country VARCHAR(100),
    is_active BOOLEAN DEFAULT true,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

-- Invoice Table
CREATE TABLE IF NOT EXISTS invoice (
                                       id BIGSERIAL PRIMARY KEY,
                                       customer_id BIGINT NOT NULL,
                                       invoice_number VARCHAR(50) UNIQUE,
    amount NUMERIC(10, 2),
    status VARCHAR(50),
    created_date DATE,
    due_date DATE,
    CONSTRAINT fk_customer FOREIGN KEY (customer_id) REFERENCES customer(id) ON DELETE CASCADE
    );

-- Sales Table
CREATE TABLE IF NOT EXISTS sales (
                                     id BIGSERIAL PRIMARY KEY,
                                     sale_date DATE,
                                     region VARCHAR(100),
    product_name VARCHAR(255),
    quantity INTEGER,
    unit_price NUMERIC(10, 2),
    total_amount NUMERIC(10, 2),
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

-- ============ Create Indexes ============

-- Report Templates Indexes
CREATE INDEX IF NOT EXISTS idx_template_code ON report_templates(template_code);
CREATE INDEX IF NOT EXISTS idx_template_active ON report_templates(is_active);
CREATE INDEX IF NOT EXISTS idx_template_created_at ON report_templates(created_at);

-- Report Executions Indexes
CREATE INDEX IF NOT EXISTS idx_execution_template_id ON report_executions(template_id);
CREATE INDEX IF NOT EXISTS idx_execution_status ON report_executions(status);
CREATE INDEX IF NOT EXISTS idx_execution_date ON report_executions(execution_date);

-- Customer Indexes
CREATE INDEX IF NOT EXISTS idx_customer_active ON customer(is_active);
CREATE INDEX IF NOT EXISTS idx_customer_email ON customer(email);

-- Invoice Indexes
CREATE INDEX IF NOT EXISTS idx_invoice_customer ON invoice(customer_id);
CREATE INDEX IF NOT EXISTS idx_invoice_status ON invoice(status);
CREATE INDEX IF NOT EXISTS idx_invoice_number ON invoice(invoice_number);
CREATE INDEX IF NOT EXISTS idx_invoice_created_date ON invoice(created_date);

-- Sales Indexes
CREATE INDEX IF NOT EXISTS idx_sales_date ON sales(sale_date);
CREATE INDEX IF NOT EXISTS idx_sales_region ON sales(region);

-- ============ Insert Sample Data ============

-- Insert sample customers
INSERT INTO customer (name, email, phone, country)
VALUES
    ('John Doe', 'john.doe@example.com', '+91-9876543210', 'India'),
    ('Jane Smith', 'jane.smith@example.com', '+91-9876543211', 'India'),
    ('Michael Johnson', 'michael.j@example.com', '+1-2025551234', 'USA'),
    ('Sarah Williams', 'sarah.w@example.com', '+44-2071838750', 'UK'),
    ('David Brown', 'david.brown@example.com', '+33-142684411', 'France')
    ON CONFLICT DO NOTHING;

-- Insert sample invoices
INSERT INTO invoice (customer_id, invoice_number, amount, status, created_date, due_date)
VALUES
    (1, 'INV-001', 5000.00, 'PAID', '2024-01-15', '2024-02-15'),
    (1, 'INV-002', 3500.00, 'PENDING', '2024-02-20', '2024-03-20'),
    (2, 'INV-003', 7500.00, 'PAID', '2024-01-10', '2024-02-10'),
    (2, 'INV-004', 2500.00, 'OVERDUE', '2023-12-15', '2024-01-15'),
    (3, 'INV-005', 10000.00, 'PAID', '2024-03-01', '2024-04-01'),
    (3, 'INV-006', 6500.00, 'PENDING', '2024-03-10', '2024-04-10'),
    (4, 'INV-007', 4500.00, 'PAID', '2024-02-05', '2024-03-05'),
    (5, 'INV-008', 8500.00, 'PENDING', '2024-03-15', '2024-04-15')
    ON CONFLICT (invoice_number) DO NOTHING;

-- Insert sample sales data
INSERT INTO sales (sale_date, region, product_name, quantity, unit_price, total_amount)
VALUES
    ('2024-01-15', 'North', 'Product A', 100, 500.00, 50000.00),
    ('2024-01-20', 'South', 'Product B', 50, 800.00, 40000.00),
    ('2024-02-10', 'East', 'Product C', 200, 300.00, 60000.00),
    ('2024-02-15', 'West', 'Product A', 75, 500.00, 37500.00),
    ('2024-03-01', 'North', 'Product D', 150, 400.00, 60000.00),
    ('2024-03-10', 'South', 'Product B', 80, 800.00, 64000.00),
    ('2024-03-15', 'East', 'Product C', 120, 300.00, 36000.00),
    ('2024-03-20', 'West', 'Product D', 100, 400.00, 40000.00);

-- Insert sample report templates with placeholder JRXML content
-- Note: Replace the JRXML content with actual compiled JRXML files
INSERT INTO report_templates
(template_code, template_name, description, jrxml_content, jpql_query, query_type, parameters_json, export_formats, is_active, version, created_by, created_at, updated_by, updated_at)
VALUES
    (
        'INVOICE_REPORT',
        'Invoice Report',
        'Generate invoice reports with customer details and payment status',
        E'\\x504B03040A00000000',  -- JRXML binary placeholder (replace with actual)
        'SELECT i FROM Invoice i WHERE i.status = :status ORDER BY i.createdDate DESC',
        'JPQL',
        '[{"name":"status","type":"String","description":"Invoice Status"},{"name":"minAmount","type":"BigDecimal","description":"Minimum Amount"}]'::jsonb,
        'pdf,excel,html,csv',
        true,
        1,
        'SYSTEM',
        CURRENT_TIMESTAMP,
        'SYSTEM',
        CURRENT_TIMESTAMP
    ),
    (
        'SALES_REPORT',
        'Sales Report',
        'Generate sales reports by region and date range',
        E'\\x504B03040A00000000',  -- JRXML binary placeholder (replace with actual)
        'SELECT s FROM Sales s WHERE s.saleDate BETWEEN :startDate AND :endDate AND s.region = :region ORDER BY s.saleDate DESC',
        'JPQL',
        '[{"name":"startDate","type":"LocalDate","description":"Start Date"},{"name":"endDate","type":"LocalDate","description":"End Date"},{"name":"region","type":"String","description":"Region"}]'::jsonb,
        'pdf,excel,html',
        true,
        1,
        'SYSTEM',
        CURRENT_TIMESTAMP,
        'SYSTEM',
        CURRENT_TIMESTAMP
    ),
    (
        'CUSTOMER_SUMMARY',
        'Customer Summary Report',
        'Generate customer summary with total purchases and orders',
        E'\\x504B03040A00000000',  -- JRXML binary placeholder (replace with actual)
        'SELECT c.id, c.name, c.email, COUNT(i.id) as orderCount, SUM(i.amount) as totalAmount FROM Customer c LEFT JOIN Invoice i ON c.id = i.customerId WHERE c.isActive = true GROUP BY c.id, c.name, c.email ORDER BY totalAmount DESC',
        'JPQL',
        '[]'::jsonb,
        'pdf,excel,csv',
        true,
        1,
        'SYSTEM',
        CURRENT_TIMESTAMP,
        'SYSTEM',
        CURRENT_TIMESTAMP
    )
    ON CONFLICT (template_code) DO NOTHING;

-- ============ Grant Permissions ============
-- Uncomment and modify if using a specific database user
-- GRANT ALL PRIVILEGES ON SCHEMA jasper_reports TO jasper_user;
-- GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA jasper_reports TO jasper_user;
-- GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA jasper_reports TO jasper_user;

-- ============ Verification Queries ============
-- Run these to verify the data was inserted correctly:
-- SELECT COUNT(*) FROM report_templates;
-- SELECT COUNT(*) FROM customer;
-- SELECT COUNT(*) FROM invoice;
-- SELECT COUNT(*) FROM sales;
-- SELECT * FROM report_templates;