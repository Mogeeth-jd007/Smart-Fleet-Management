CREATE TABLE deliveries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    delivery_number VARCHAR(32) NOT NULL,
    pickup_label VARCHAR(120) NOT NULL,
    pickup_address VARCHAR(500) NOT NULL,
    destination_label VARCHAR(120) NOT NULL,
    destination_address VARCHAR(500) NOT NULL,
    package_description VARCHAR(500) NOT NULL,
    weight_kg DECIMAL(12, 2) NOT NULL,
    scheduled_at TIMESTAMP(6) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_deliveries_delivery_number UNIQUE (delivery_number),
    CONSTRAINT chk_deliveries_weight_non_negative CHECK (weight_kg >= 0),
    CONSTRAINT chk_deliveries_status CHECK (status IN ('PENDING', 'ASSIGNED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')),
    INDEX idx_deliveries_status (status),
    INDEX idx_deliveries_scheduled_at (scheduled_at),
    INDEX idx_deliveries_status_scheduled (status, scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE delivery_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    delivery_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    assigned_at TIMESTAMP(6) NOT NULL,
    released_at TIMESTAMP(6) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_assignments_delivery FOREIGN KEY (delivery_id) REFERENCES deliveries(id),
    CONSTRAINT fk_assignments_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_assignments_driver FOREIGN KEY (driver_id) REFERENCES drivers(id),
    INDEX idx_assignments_delivery (delivery_id),
    INDEX idx_assignments_vehicle_active (vehicle_id, active),
    INDEX idx_assignments_driver_active (driver_id, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE delivery_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    delivery_id BIGINT NOT NULL,
    old_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    changed_by_user_id BIGINT NOT NULL,
    changed_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_history_delivery FOREIGN KEY (delivery_id) REFERENCES deliveries(id),
    CONSTRAINT fk_history_changed_by FOREIGN KEY (changed_by_user_id) REFERENCES users(id),
    INDEX idx_history_delivery_changed (delivery_id, changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
