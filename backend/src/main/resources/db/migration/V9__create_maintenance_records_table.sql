CREATE TABLE maintenance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    service_date DATE NOT NULL,
    odometer_at_service_km DECIMAL(12, 2) NOT NULL,
    description VARCHAR(500) NOT NULL,
    cost DECIMAL(12, 2) NOT NULL,
    service_interval_km DECIMAL(12, 2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_maintenance_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT chk_maintenance_odometer_non_negative CHECK (odometer_at_service_km >= 0),
    CONSTRAINT chk_maintenance_cost_non_negative CHECK (cost >= 0),
    CONSTRAINT chk_maintenance_interval_positive CHECK (service_interval_km > 0),
    INDEX idx_maintenance_vehicle_date (vehicle_id, service_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
