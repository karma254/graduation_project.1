USE springboot;

CREATE TABLE IF NOT EXISTS sensor (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sensor_code VARCHAR(100),
    sensor_name VARCHAR(200),
    sensor_type VARCHAR(100),
    model VARCHAR(200),
    device_id BIGINT,
    unit VARCHAR(30),
    min_value DOUBLE,
    max_value DOUBLE,
    status INT DEFAULT 1,
    description TEXT,
    create_time DATETIME,
    update_time DATETIME,
    INDEX idx_sensor_device (device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
