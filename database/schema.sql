-- MediShare Final Phase v1.0 complete database schema
-- Run this script in MySQL Workbench or with: mysql -u root -p < database/schema.sql

CREATE DATABASE IF NOT EXISTS medishare
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE medishare;

CREATE TABLE IF NOT EXISTS facilities (
    facility_id INT PRIMAPINIG KEY AUTO_INCREMENT,
    facility_code VARCHAR(20) NOT NULL UNIQUE,
    facility_name VARCHAR(120) NOT NULL,
    facility_type VARCHAR(20) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(80) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_facility_type CHECK (facility_type IN ('HOSPITAL', 'CLINIC', 'PHARMACY'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    facility_id INT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_user_role CHECK (role IN ('ADMIN', 'FACILITY_MANAGER'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS medicines (
    medicine_id INT PRIMARY KEY AUTO_INCREMENT,
    medicine_code VARCHAR(20) NOT NULL UNIQUE,
    generic_name VARCHAR(120) NOT NULL,
    strength VARCHAR(40) NOT NULL,
    dosage_form VARCHAR(40) NOT NULL,
    category VARCHAR(60) NOT NULL,
    reorder_level INT NOT NULL DEFAULT 20,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_medicine_reorder CHECK (reorder_level >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS inventory_batches (
    batch_id INT PRIMARY KEY AUTO_INCREMENT,
    facility_id INT NOT NULL,
    medicine_id INT NOT NULL,
    batch_number VARCHAR(50) NOT NULL,
    quantity INT NOT NULL,
    expiry_date DATE NOT NULL,
    received_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_batch_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_batch_medicine FOREIGN KEY (medicine_id)
        REFERENCES medicines(medicine_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT uq_facility_medicine_batch UNIQUE (facility_id, medicine_id, batch_number),
    CONSTRAINT chk_batch_quantity CHECK (quantity >= 0),
    INDEX idx_batch_facility_expiry (facility_id, expiry_date),
    INDEX idx_batch_medicine (medicine_id)
) ENGINE=InnoDB;

-- Final-phase redistribution tables. Safe for new installs.
-- MySQL 8 does not allow CHECK constraints to reference columns that also
-- participate in foreign keys with referential actions. The application
-- enforces source_facility_id <> destination_facility_id in TransferDAO.
CREATE TABLE IF NOT EXISTS transfer_requests (
    request_id INT PRIMARY KEY AUTO_INCREMENT,
    source_facility_id INT NOT NULL,
    destination_facility_id INT NOT NULL,
    medicine_id INT NOT NULL,
    batch_id INT NOT NULL,
    batch_number VARCHAR(50) NOT NULL,
    expiry_date DATE NOT NULL,
    requested_quantity INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_by INT NOT NULL,
    reviewed_by INT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP NULL DEFAULT NULL,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT fk_transfer_source FOREIGN KEY (source_facility_id)
        REFERENCES facilities(facility_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_destination FOREIGN KEY (destination_facility_id)
        REFERENCES facilities(facility_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_medicine FOREIGN KEY (medicine_id)
        REFERENCES medicines(medicine_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_batch FOREIGN KEY (batch_id)
        REFERENCES inventory_batches(batch_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_requester FOREIGN KEY (requested_by)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_transfer_quantity CHECK (requested_quantity > 0),
    CONSTRAINT chk_transfer_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED')),
    INDEX idx_transfer_source_status (source_facility_id, status),
    INDEX idx_transfer_destination_status (destination_facility_id, status),
    INDEX idx_transfer_requested_at (requested_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS stock_movements (
    movement_id INT PRIMARY KEY AUTO_INCREMENT,
    transfer_request_id INT NOT NULL,
    facility_id INT NOT NULL,
    medicine_id INT NOT NULL,
    batch_number VARCHAR(50) NOT NULL,
    expiry_date DATE NOT NULL,
    movement_type VARCHAR(20) NOT NULL,
    quantity INT NOT NULL,
    performed_by INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_movement_request FOREIGN KEY (transfer_request_id)
        REFERENCES transfer_requests(request_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_movement_facility FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_movement_medicine FOREIGN KEY (medicine_id)
        REFERENCES medicines(medicine_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_movement_user FOREIGN KEY (performed_by)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_movement_type CHECK (movement_type IN ('TRANSFER_OUT', 'TRANSFER_IN')),
    CONSTRAINT chk_movement_quantity CHECK (quantity > 0),
    INDEX idx_movement_facility_date (facility_id, created_at),
    INDEX idx_movement_request (transfer_request_id)
) ENGINE=InnoDB;
