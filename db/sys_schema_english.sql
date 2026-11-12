-- Industrial Intelligent Decision Platform Database Script

-- Create database if not exists
CREATE DATABASE IF NOT EXISTS springboot DEFAULT CHARACTER SET utf8;

USE springboot;

-- Drop existing tables (in dependency order)
DROP TABLE IF EXISTS alert;
DROP TABLE IF EXISTS anomaly_verification;
DROP TABLE IF EXISTS maintenance_execution;
DROP TABLE IF EXISTS maintenance_record;
DROP TABLE IF EXISTS device_modify_request;
DROP TABLE IF EXISTS task;
DROP TABLE IF EXISTS alert_threshold;
DROP TABLE IF EXISTS workshop_layout;
DROP TABLE IF EXISTS system_config;
DROP TABLE IF EXISTS anomaly_record;
DROP TABLE IF EXISTS device_data;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS tb_user;

-- User table
CREATE TABLE tb_user(
  id BIGINT AUTO_INCREMENT COMMENT 'ID',
  username VARCHAR(100) COMMENT 'Username',
  password VARCHAR(100) COMMENT 'Password',
  CONSTRAINT pk_tb_user PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- Device table
CREATE TABLE device (
  id BIGINT AUTO_INCREMENT COMMENT 'Device ID',
  device_code VARCHAR(100) COMMENT 'Device Code',
  device_name VARCHAR(200) COMMENT 'Device Name',
  device_type VARCHAR(100) COMMENT 'Device Type',
  model VARCHAR(200) COMMENT 'Model',
  manufacturer VARCHAR(200) COMMENT 'Manufacturer',
  workshop VARCHAR(100) COMMENT 'Workshop',
  location VARCHAR(255) COMMENT 'Location',
  production_time DATETIME COMMENT 'Production Time',
  installation_date DATETIME COMMENT 'Installation Date',
  warranty_period INT COMMENT 'Warranty Period (months)',
  maintenance_record TEXT COMMENT 'Maintenance Record',
  status INT COMMENT 'Device Status: 0-offline, 1-online, 2-fault',
  description TEXT COMMENT 'Description',
  create_time DATETIME COMMENT 'Create Time',
  update_time DATETIME COMMENT 'Update Time',
  CONSTRAINT pk_device PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- Device data table
CREATE TABLE device_data (
  id BIGINT AUTO_INCREMENT COMMENT 'Data ID',
  device_id BIGINT COMMENT 'Device ID',
  collect_time DATETIME COMMENT 'Collect Time',
  temperature DOUBLE COMMENT 'Temperature',
  pressure DOUBLE COMMENT 'Pressure',
  vibration DOUBLE COMMENT 'Vibration',
  humidity DOUBLE COMMENT 'Humidity',
  current DOUBLE COMMENT 'Current',
  voltage DOUBLE COMMENT 'Voltage',
  other_data TEXT COMMENT 'Other Data',
  create_time DATETIME COMMENT 'Create Time',
  CONSTRAINT pk_device_data PRIMARY KEY(id),
  CONSTRAINT fk_device_data_device FOREIGN KEY(device_id) REFERENCES device(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- Anomaly record table
CREATE TABLE anomaly_record (
  id BIGINT AUTO_INCREMENT COMMENT 'Anomaly ID',
  device_id BIGINT COMMENT 'Device ID',
  anomaly_time DATETIME COMMENT 'Anomaly Time',
  anomaly_type VARCHAR(100) COMMENT 'Anomaly Type',
  anomaly_value DOUBLE COMMENT 'Anomaly Value',
  normal_range VARCHAR(200) COMMENT 'Normal Range',
  description TEXT COMMENT 'Description',
  status INT COMMENT 'Process Status: 0-unprocessed, 1-processed',
  create_time DATETIME COMMENT 'Create Time',
  update_time DATETIME COMMENT 'Update Time',
  CONSTRAINT pk_anomaly_record PRIMARY KEY(id),
  CONSTRAINT fk_anomaly_record_device FOREIGN KEY(device_id) REFERENCES device(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- Alert table
CREATE TABLE alert (
  id BIGINT AUTO_INCREMENT COMMENT 'Alert ID',
  anomaly_id BIGINT COMMENT 'Anomaly ID',
  alert_level INT COMMENT 'Alert Level: 1-normal, 2-important, 3-emergency',
  alert_time DATETIME COMMENT 'Alert Time',
  alert_message TEXT COMMENT 'Alert Message',
  status INT COMMENT 'Process Status: 0-unprocessed, 1-processing, 2-processed',
  handler VARCHAR(100) COMMENT 'Handler',
  handle_time DATETIME COMMENT 'Handle Time',
  handle_remark TEXT COMMENT 'Handle Remark',
  create_time DATETIME COMMENT 'Create Time',
  update_time DATETIME COMMENT 'Update Time',
  CONSTRAINT pk_alert PRIMARY KEY(id),
  CONSTRAINT fk_alert_anomaly FOREIGN KEY(anomaly_id) REFERENCES anomaly_record(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- Provision users separately; do not ship shared passwords.

-- Insert device data (20 devices)
INSERT INTO device (device_code, device_name, device_type, model, workshop, status, description, create_time, update_time) VALUES
('DEV001', 'Injection Molding Machine A', 'Injection Molding Machine', 'IM-1200', 'Workshop 1', 1, 'Mainly for producing plastic shells', NOW(), NOW()),
('DEV002', 'Injection Molding Machine B', 'Injection Molding Machine', 'IM-1500', 'Workshop 1', 1, 'Mainly for producing plastic parts', NOW(), NOW()),
('DEV003', 'Injection Molding Machine C', 'Injection Molding Machine', 'IM-2000', 'Workshop 1', 1, 'Mainly for large injection parts', NOW(), NOW()),
('DEV004', 'Press Machine A', 'Press Machine', 'PM-800', 'Workshop 2', 1, 'Mainly for metal stamping', NOW(), NOW()),
('DEV005', 'Press Machine B', 'Press Machine', 'PM-1000', 'Workshop 2', 1, 'Mainly for large metal stamping', NOW(), NOW()),
('DEV006', 'Press Machine C', 'Press Machine', 'PM-600', 'Workshop 2', 1, 'Mainly for small parts stamping', NOW(), NOW()),
('DEV007', 'CNC Machine A', 'CNC Machine', 'CNC-2000', 'Workshop 3', 1, 'Mainly for precision machining', NOW(), NOW()),
('DEV008', 'CNC Machine B', 'CNC Machine', 'CNC-1500', 'Workshop 3', 1, 'Mainly for batch processing', NOW(), NOW()),
('DEV009', 'CNC Machine C', 'CNC Machine', 'CNC-2500', 'Workshop 3', 1, 'Mainly for large parts processing', NOW(), NOW()),
('DEV010', 'Packaging Machine A', 'Packaging Machine', 'PK-500', 'Workshop 4', 1, 'Mainly for product packaging', NOW(), NOW()),
('DEV011', 'Packaging Machine B', 'Packaging Machine', 'PK-800', 'Workshop 4', 1, 'Mainly for large product packaging', NOW(), NOW()),
('DEV012', 'Assembly Line A', 'Assembly Line', 'APL-200', 'Workshop 5', 1, 'Product assembly line', NOW(), NOW()),
('DEV013', 'Inspection Line B', 'Inspection Line', 'ITL-100', 'Workshop 5', 1, 'Quality inspection line', NOW(), NOW()),
('DEV014', 'Robot A', 'Robot', 'IRB-1600', 'Workshop 6', 1, 'For welding operations', NOW(), NOW()),
('DEV015', 'Robot B', 'Robot', 'IRB-1200', 'Workshop 6', 1, 'For precision assembly', NOW(), NOW()),
('DEV016', 'Centrifugal Pump A', 'Centrifugal Pump', 'CR100-20', 'Power Workshop', 1, 'For liquid transportation', NOW(), NOW()),
('DEV017', 'Centrifugal Pump B', 'Centrifugal Pump', 'CR150-30', 'Power Workshop', 1, 'For high pressure transportation', NOW(), NOW()),
('DEV018', 'Air Compressor A', 'Air Compressor', 'GA75', 'Power Workshop', 1, 'Provides compressed air', NOW(), NOW()),
('DEV019', 'Air Compressor B', 'Air Compressor', 'GA110', 'Power Workshop', 1, 'Provides high pressure compressed air', NOW(), NOW()),
('DEV020', 'Cooling Tower A', 'Cooling Tower', 'CT-100', 'Power Workshop', 1, 'For equipment cooling', NOW(), NOW());

-- Generate device data
DELIMITER //
CREATE PROCEDURE generate_device_data()
BEGIN
  DECLARE i INT DEFAULT 0;
  DECLARE device_id BIGINT;
  DECLARE collect_time DATETIME;
  DECLARE temp DOUBLE;
  DECLARE press DOUBLE;
  DECLARE vibr DOUBLE;
  DECLARE humi DOUBLE;
  DECLARE curr DOUBLE;
  DECLARE volt DOUBLE;
  
  -- Generate 24 hours of data for each device, one record every 10 minutes
  WHILE i < 20 DO
    SET device_id = i + 1;
    SET collect_time = NOW() - INTERVAL 24 HOUR;
    
    WHILE collect_time < NOW() DO
      -- Generate random data, simulating normal operation
      SET temp = 45 + RAND() * 10;
      SET press = 1.2 + RAND() * 0.3;
      SET vibr = 0.5 + RAND() * 0.2;
      SET humi = 40 + RAND() * 10;
      SET curr = 10 + RAND() * 2;
      SET volt = 220 + RAND() * 5;
      
      -- Insert data
      INSERT INTO device_data (device_id, collect_time, temperature, pressure, vibration, humidity, current, voltage, create_time)
      VALUES (device_id, collect_time, temp, press, vibr, humi, curr, volt, NOW());
      
      -- Add 10 minutes
      SET collect_time = collect_time + INTERVAL 10 MINUTE;
    END WHILE;
    
    SET i = i + 1;
  END WHILE;
END //
DELIMITER ;

-- Execute stored procedure to generate data
CALL generate_device_data();

-- Drop stored procedure
DROP PROCEDURE IF EXISTS generate_device_data;

-- Generate anomaly records and alerts
INSERT INTO anomaly_record (device_id, anomaly_time, anomaly_type, anomaly_value, normal_range, description, status, create_time, update_time) VALUES
(1, NOW() - INTERVAL 2 HOUR, 'Temperature Anomaly', 65.5, '45-55°C', 'Device temperature too high', 0, NOW(), NOW()),
(3, NOW() - INTERVAL 4 HOUR, 'Vibration Anomaly', 1.2, '0.5-0.7', 'Device vibration too large', 0, NOW(), NOW()),
(5, NOW() - INTERVAL 6 HOUR, 'Pressure Anomaly', 8.5, '1.0-3.0', 'Device pressure too high', 0, NOW(), NOW()),
(7, NOW() - INTERVAL 8 HOUR, 'Current Anomaly', 25.5, '10-15A', 'Device current too high', 0, NOW(), NOW()),
(9, NOW() - INTERVAL 10 HOUR, 'Voltage Anomaly', 250.0, '220-240V', 'Device voltage too high', 0, NOW(), NOW());

-- Generate alerts
INSERT INTO alert (anomaly_id, alert_level, alert_time, alert_message, status, create_time, update_time) VALUES
(1, 2, NOW() - INTERVAL 2 HOUR, 'Injection Molding Machine A temperature anomaly, current temperature 65.5°C, exceeding normal range', 0, NOW(), NOW()),
(2, 3, NOW() - INTERVAL 4 HOUR, 'Press Machine A vibration anomaly, current vibration value 1.2, exceeding normal range', 0, NOW(), NOW()),
(3, 2, NOW() - INTERVAL 6 HOUR, 'Press Machine B pressure anomaly, current pressure 8.5, exceeding normal range', 0, NOW(), NOW()),
(4, 3, NOW() - INTERVAL 8 HOUR, 'CNC Machine A current anomaly, current value 25.5A, exceeding normal range', 0, NOW(), NOW()),
(5, 2, NOW() - INTERVAL 10 HOUR, 'CNC Machine B voltage anomaly, current voltage 250.0V, exceeding normal range', 0, NOW(), NOW());

-- Commit transaction
COMMIT;
