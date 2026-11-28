-- MySQL schema
CREATE DATABASE IF NOT EXISTS pharmacy_db;
USE pharmacy_db;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,
    role VARCHAR(40) DEFAULT 'PHARMACIST',
    created_at VARCHAR(32)
);

CREATE TABLE IF NOT EXISTS medications (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(30) NOT NULL,
    stock INT NOT NULL,
    dosage DOUBLE NOT NULL,
    batch VARCHAR(64) NOT NULL,
    extra DOUBLE NOT NULL
);

CREATE TABLE IF NOT EXISTS invoices (
    invoice_no VARCHAR(40) PRIMARY KEY,
    patient_name VARCHAR(120) NOT NULL,
    medication_id VARCHAR(32) NOT NULL,
    medication_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    unit_price DOUBLE NOT NULL,
    subtotal DOUBLE NOT NULL,
    gst_amount DOUBLE NOT NULL,
    total_amount DOUBLE NOT NULL,
    created_at VARCHAR(32) NOT NULL,
    FOREIGN KEY (medication_id) REFERENCES medications(id) ON DELETE CASCADE
);
