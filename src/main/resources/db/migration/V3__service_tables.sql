-- Tables formerly created by service @PostConstruct methods. Existing tables are preserved.
CREATE TABLE IF NOT EXISTS device_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT,
    collect_time DATETIME,
    temperature DOUBLE,
    pressure DOUBLE,
    vibration DOUBLE,
    humidity DOUBLE,
    current DOUBLE,
    voltage DOUBLE,
    other_data TEXT,
    create_time DATETIME,
    INDEX idx_device_data_device_id(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS anomaly_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT,
    anomaly_time DATETIME,
    anomaly_type VARCHAR(100),
    anomaly_value DOUBLE,
    normal_range VARCHAR(200),
    description TEXT,
    status INT,
    create_time DATETIME,
    update_time DATETIME,
    INDEX idx_anomaly_record_device_id(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS alarm (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT,
    anomaly_record_id BIGINT,
    alarm_level VARCHAR(20),
    alarm_time DATETIME,
    alarm_status VARCHAR(20),
    handler VARCHAR(100),
    handle_time DATETIME,
    handle_remark TEXT,
    INDEX idx_alarm_device(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS maintenance_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT,
    device_code VARCHAR(100),
    fault_name VARCHAR(200),
    fault_description TEXT,
    cause_analysis TEXT,
    maintenance_steps TEXT,
    replaced_parts TEXT,
    maintenance_result TEXT,
    maintenance_person VARCHAR(100),
    maintenance_time DATETIME,
    remark TEXT,
    status INT,
    create_time DATETIME,
    update_time DATETIME,
    INDEX idx_maintenance_record_device_id(device_id),
    INDEX idx_maintenance_record_time(maintenance_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS maintenance_plan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    maintenance_type VARCHAR(100) NOT NULL,
    maintenance_cycle INT NOT NULL,
    next_maintenance_time DATETIME NOT NULL,
    remark TEXT,
    create_time DATETIME,
    update_time DATETIME,
    INDEX idx_maintenance_plan_device_id(device_id),
    INDEX idx_maintenance_plan_next_time(next_maintenance_time),
    CONSTRAINT fk_maintenance_plan_device FOREIGN KEY(device_id) REFERENCES device(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS maintenance_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    device_id BIGINT NOT NULL,
    maintenance_type VARCHAR(100) NOT NULL,
    maintenance_cycle INT NOT NULL,
    scheduled_time DATETIME NOT NULL,
    status VARCHAR(20) NOT NULL,
    execution_time DATETIME,
    executor VARCHAR(100),
    execution_result TEXT,
    remark TEXT,
    create_time DATETIME,
    update_time DATETIME,
    UNIQUE KEY uk_plan_scheduled(plan_id, scheduled_time),
    INDEX idx_maintenance_task_device_id(device_id),
    INDEX idx_maintenance_task_status(status),
    INDEX idx_maintenance_task_scheduled_time(scheduled_time),
    CONSTRAINT fk_maintenance_task_plan FOREIGN KEY(plan_id) REFERENCES maintenance_plan(id) ON DELETE CASCADE,
    CONSTRAINT fk_maintenance_task_device FOREIGN KEY(device_id) REFERENCES device(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS diagnosis_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    anomaly_record_id BIGINT NOT NULL,
    alarm_id BIGINT NOT NULL,
    diagnosis_time DATETIME,
    possible_faults LONGTEXT,
    recommended_solutions LONGTEXT,
    diagnosis_confidence DOUBLE,
    CONSTRAINT fk_diagnosis_report_anomaly FOREIGN KEY(anomaly_record_id) REFERENCES anomaly_record(id),
    CONSTRAINT fk_diagnosis_report_alarm FOREIGN KEY(alarm_id) REFERENCES alarm(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
    INDEX idx_sensor_device(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
