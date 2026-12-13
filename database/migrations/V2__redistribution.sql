-- MediShare Final Phase migration V2
-- Run this once against an existing Phase 1 database. It preserves Phase 1 data.
USE medishare;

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
    completed_at TIMESTAMP NULL DEEFAULT NULL,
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
