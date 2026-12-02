CREATE TABLE fuel_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    recorded_at TIMESTAMP(6) NOT NULL,
    odometer_km DECIMAL(12, 2) NOT NULL,
    fuel_litres DECIMAL(10, 2) NOT NULL,
    total_cost DECIMAL(12, 2) NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_fuel_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_fuel_created_by FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_fuel_odometer_non_negative CHECK (odometer_km >= 0),
    CONSTRAINT chk_fuel_litres_positive CHECK (fuel_litres > 0),
    CONSTRAINT chk_fuel_cost_non_negative CHECK (total_cost >= 0),
    INDEX idx_fuel_vehicle_recorded (vehicle_id, recorded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
