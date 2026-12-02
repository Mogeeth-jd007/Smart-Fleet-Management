CREATE TABLE route_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    delivery_id BIGINT NULL,
    vehicle_id BIGINT NOT NULL,
    origin_label VARCHAR(120) NOT NULL,
    origin_address VARCHAR(500) NOT NULL,
    origin_latitude DECIMAL(9, 6) NULL,
    origin_longitude DECIMAL(9, 6) NULL,
    estimated_distance_km DECIMAL(10, 2) NULL,
    calculation_method VARCHAR(80) NOT NULL,
    distance_type VARCHAR(80) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_route_plans_delivery FOREIGN KEY (delivery_id) REFERENCES deliveries(id),
    CONSTRAINT fk_route_plans_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    INDEX idx_route_plans_delivery (delivery_id),
    INDEX idx_route_plans_vehicle (vehicle_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE route_stops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    route_plan_id BIGINT NOT NULL,
    stop_id VARCHAR(64) NOT NULL,
    stop_order INT NOT NULL,
    original_order INT NOT NULL,
    label VARCHAR(120) NOT NULL,
    address VARCHAR(500) NOT NULL,
    latitude DECIMAL(9, 6) NULL,
    longitude DECIMAL(9, 6) NULL,
    CONSTRAINT fk_route_stops_plan FOREIGN KEY (route_plan_id) REFERENCES route_plans(id) ON DELETE CASCADE,
    INDEX idx_route_stops_plan_order (route_plan_id, stop_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
