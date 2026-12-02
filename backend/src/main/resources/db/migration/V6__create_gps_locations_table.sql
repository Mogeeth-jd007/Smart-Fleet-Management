CREATE TABLE gps_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    latitude DECIMAL(9, 6) NOT NULL,
    longitude DECIMAL(9, 6) NOT NULL,
    speed_kph DECIMAL(6, 2) NOT NULL,
    recorded_at TIMESTAMP(6) NOT NULL,
    source VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_gps_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT chk_gps_latitude CHECK (latitude >= -90 AND latitude <= 90),
    CONSTRAINT chk_gps_longitude CHECK (longitude >= -180 AND longitude <= 180),
    CONSTRAINT chk_gps_speed_non_negative CHECK (speed_kph >= 0),
    CONSTRAINT chk_gps_source CHECK (source IN ('SIMULATED')),
    INDEX idx_gps_vehicle_recorded (vehicle_id, recorded_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
