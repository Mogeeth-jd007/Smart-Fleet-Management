CREATE TABLE drivers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(32) NOT NULL,
    licence_number VARCHAR(64) NOT NULL,
    licence_expiry_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_drivers_licence_number UNIQUE (licence_number),
    INDEX idx_drivers_active (active),
    INDEX idx_drivers_full_name (full_name),
    INDEX idx_drivers_phone (phone),
    INDEX idx_drivers_licence_expiry (licence_expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
