CREATE TABLE hardware_acquisition_config (
    id INT NOT NULL PRIMARY KEY,
    device_id BIGINT NULL,
    device_name VARCHAR(80) NOT NULL DEFAULT 'ESP32真实温度探头',
    port_name VARCHAR(128) NOT NULL DEFAULT 'COM3',
    baud_rate INT NOT NULL DEFAULT 115200,
    temperature_limit DOUBLE NOT NULL DEFAULT 30,
    trigger_count INT NOT NULL DEFAULT 3,
    recovery_count INT NOT NULL DEFAULT 3,
    hysteresis DOUBLE NOT NULL DEFAULT 0.5,
    stale_seconds INT NOT NULL DEFAULT 8,
    auto_connect BOOLEAN NOT NULL DEFAULT TRUE,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_hardware_device FOREIGN KEY (device_id) REFERENCES device(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO hardware_acquisition_config (id) VALUES (1);

-- A nullable unique slot permits only one open episode for this single collector.
-- Restarts and USB interruptions keep the episode open until valid recovery samples arrive.
CREATE TABLE hardware_temperature_episode (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    anomaly_id BIGINT NOT NULL,
    alarm_id BIGINT NULL,
    temperature_limit DOUBLE NOT NULL,
    peak_temperature DOUBLE NOT NULL,
    started_at DATETIME(3) NOT NULL,
    recovered_at DATETIME(3) NULL,
    active_slot TINYINT NULL,
    UNIQUE KEY ux_hardware_active_episode (active_slot),
    INDEX idx_hardware_episode_device (device_id, started_at),
    CONSTRAINT fk_hardware_episode_device FOREIGN KEY (device_id) REFERENCES device(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_device_data_device_time ON device_data (device_id, collect_time);
