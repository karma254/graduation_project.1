-- 工业智能决策平台数据库脚本

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS springboot DEFAULT CHARACTER SET utf8;

USE springboot;

-- 删除已有表（按依赖关系顺序）
DROP TABLE IF EXISTS alert;
DROP TABLE IF EXISTS anomaly_verification;
DROP TABLE IF EXISTS workflow_event;
DROP TABLE IF EXISTS maintenance_execution_review;
DROP TABLE IF EXISTS maintenance_execution;
DROP TABLE IF EXISTS maintenance_record;
DROP TABLE IF EXISTS device_modify_request;
DROP TABLE IF EXISTS task;
DROP TABLE IF EXISTS alarm;
DROP TABLE IF EXISTS alert_threshold;
DROP TABLE IF EXISTS workshop_layout;
DROP TABLE IF EXISTS system_config;
DROP TABLE IF EXISTS anomaly_record;
DROP TABLE IF EXISTS device_data;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS tb_user;

-- 用户表
CREATE TABLE tb_user(
  id BIGINT AUTO_INCREMENT COMMENT '编号',
  username VARCHAR(100) COMMENT '用户名',
  password VARCHAR(100) COMMENT '密码',
  role INT DEFAULT 4,
  real_name VARCHAR(100),
  department VARCHAR(100),
  phone VARCHAR(30),
  status INT DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_tb_user PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 设备表
CREATE TABLE device (
  id BIGINT AUTO_INCREMENT COMMENT '设备ID',
  device_code VARCHAR(100) COMMENT '设备编码',
  device_name VARCHAR(200) COMMENT '设备名称',
  device_type VARCHAR(100) COMMENT '设备类型',
  model VARCHAR(200) COMMENT '设备型号',
  manufacturer VARCHAR(200) COMMENT '制造商',
  workshop VARCHAR(100) COMMENT '所属车间',
  location VARCHAR(255) COMMENT '安装位置',
  production_time DATETIME COMMENT '投产时间',
  installation_date DATETIME COMMENT '安装日期',
  warranty_period INT COMMENT '保修期（月）',
  maintenance_record TEXT COMMENT '维护记录',
  status INT COMMENT '设备状态：0-离线，1-在线，2-故障',
  description TEXT COMMENT '设备描述',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_device PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 设备数据表
CREATE TABLE device_data (
  id BIGINT AUTO_INCREMENT COMMENT '数据ID',
  device_id BIGINT COMMENT '设备ID',
  collect_time DATETIME COMMENT '采集时间',
  temperature DOUBLE COMMENT '温度',
  pressure DOUBLE COMMENT '压力',
  vibration DOUBLE COMMENT '振动',
  humidity DOUBLE COMMENT '湿度',
  current DOUBLE COMMENT '电流',
  voltage DOUBLE COMMENT '电压',
  other_data TEXT COMMENT '其他数据',
  create_time DATETIME COMMENT '创建时间',
  CONSTRAINT pk_device_data PRIMARY KEY(id),
  CONSTRAINT fk_device_data_device FOREIGN KEY(device_id) REFERENCES device(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 异常记录表
CREATE TABLE anomaly_record (
  id BIGINT AUTO_INCREMENT COMMENT '异常ID',
  device_id BIGINT COMMENT '设备ID',
  anomaly_time DATETIME COMMENT '异常时间',
  anomaly_type VARCHAR(100) COMMENT '异常类型',
  anomaly_value DOUBLE COMMENT '异常值',
  normal_range VARCHAR(200) COMMENT '正常范围',
  description TEXT COMMENT '异常描述',
  status INT COMMENT '处理状态：0-未处理，1-已处理',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_anomaly_record PRIMARY KEY(id),
  CONSTRAINT fk_anomaly_record_device FOREIGN KEY(device_id) REFERENCES device(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 告警表
CREATE TABLE alert (
  id BIGINT AUTO_INCREMENT COMMENT '告警ID',
  anomaly_id BIGINT COMMENT '异常ID',
  alert_level INT COMMENT '告警级别：1-一般，2-重要，3-紧急',
  alert_time DATETIME COMMENT '告警时间',
  alert_message TEXT COMMENT '告警信息',
  status INT COMMENT '处理状态：0-未处理，1-处理中，2-已处理',
  handler VARCHAR(100) COMMENT '处理人',
  handle_time DATETIME COMMENT '处理时间',
  handle_remark TEXT COMMENT '处理备注',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_alert PRIMARY KEY(id),
  CONSTRAINT fk_alert_anomaly FOREIGN KEY(anomaly_id) REFERENCES anomaly_record(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 设备修改申请表
CREATE TABLE device_modify_request (
  id BIGINT AUTO_INCREMENT COMMENT '申请ID',
  device_id BIGINT COMMENT '设备ID',
  user_id BIGINT COMMENT '用户ID',
  request_type VARCHAR(100) COMMENT '申请类型',
  request_content TEXT COMMENT '申请内容',
  status INT COMMENT '处理状态：1-待处理，2-已处理，3-驳回',
  handler_id VARCHAR(100) COMMENT '处理人ID',
  handle_result TEXT COMMENT '处理结果',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_device_modify_request PRIMARY KEY(id),
  CONSTRAINT fk_device_modify_request_device FOREIGN KEY(device_id) REFERENCES device(id),
  CONSTRAINT fk_device_modify_request_user FOREIGN KEY(user_id) REFERENCES tb_user(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 告警中心实际使用的 alarm 表（与历史 alert 表并存）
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
) CHARSET=utf8 ENGINE=InnoDB;

-- 任务表
CREATE TABLE task (
  id BIGINT AUTO_INCREMENT COMMENT '任务ID',
  task_name VARCHAR(200) COMMENT '任务名称',
  task_type VARCHAR(100) COMMENT '任务类型',
  user_id BIGINT COMMENT '用户ID',
  device_id BIGINT COMMENT '设备ID',
  alarm_id BIGINT COMMENT '来源告警ID（alarm 表）',
  task_content TEXT COMMENT '任务内容',
  status INT COMMENT '任务状态：1-待执行，2-执行中，3-已完成，4-已过期',
  start_time DATETIME COMMENT '开始时间',
  end_time DATETIME COMMENT '结束时间',
  remark TEXT COMMENT '备注',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  INDEX idx_task_alarm_id(alarm_id),
  CONSTRAINT pk_task PRIMARY KEY(id),
  CONSTRAINT fk_task_user FOREIGN KEY(user_id) REFERENCES tb_user(id),
  CONSTRAINT fk_task_device FOREIGN KEY(device_id) REFERENCES device(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 异常核实表
CREATE TABLE anomaly_verification (
  id BIGINT AUTO_INCREMENT COMMENT '核实ID',
  alert_id BIGINT COMMENT '告警ID',
  anomaly_id BIGINT COMMENT '异常ID',
  user_id BIGINT COMMENT '用户ID',
  verification_result VARCHAR(100) COMMENT '核实结果',
  verification_remark TEXT COMMENT '核实备注',
  handling_process TEXT COMMENT '处理过程',
  handling_result VARCHAR(100) COMMENT '处理结果',
  status INT COMMENT '状态：1-已核实，2-处理中，3-已完成',
  verification_time DATETIME COMMENT '核实时间',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_anomaly_verification PRIMARY KEY(id),
  CONSTRAINT fk_anomaly_verification_alert FOREIGN KEY(alert_id) REFERENCES alert(id),
  CONSTRAINT fk_anomaly_verification_anomaly FOREIGN KEY(anomaly_id) REFERENCES anomaly_record(id),
  CONSTRAINT fk_anomaly_verification_user FOREIGN KEY(user_id) REFERENCES tb_user(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 维修执行表
CREATE TABLE maintenance_execution (
  id BIGINT AUTO_INCREMENT COMMENT '执行ID',
  task_id BIGINT COMMENT '关联任务ID',
  solution_id BIGINT COMMENT '解决方案ID',
  fault_id BIGINT COMMENT '故障ID',
  device_id BIGINT COMMENT '设备ID',
  user_id BIGINT COMMENT '用户ID',
  execution_steps TEXT COMMENT '执行步骤',
  used_tools VARCHAR(255) COMMENT '使用工具',
  execution_result TEXT COMMENT '执行结果',
  status INT COMMENT '状态：0-待执行，1-执行中，2-待复核，3-执行失败，4-已关闭，5-退回整改',
  start_time DATETIME COMMENT '开始时间',
  end_time DATETIME COMMENT '结束时间',
  remark TEXT COMMENT '备注',
  reviewer_id BIGINT COMMENT '复核人ID',
  review_result INT COMMENT '复核结果：0-退回，1-通过',
  review_remark TEXT COMMENT '复核意见',
  review_time DATETIME COMMENT '复核时间',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  UNIQUE KEY ux_maintenance_execution_task(task_id),
  CONSTRAINT pk_maintenance_execution PRIMARY KEY(id),
  CONSTRAINT fk_maintenance_execution_device FOREIGN KEY(device_id) REFERENCES device(id),
  CONSTRAINT fk_maintenance_execution_user FOREIGN KEY(user_id) REFERENCES tb_user(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 每一次复核均追加记录，旧维修记录保留原有最近一次复核字段
CREATE TABLE maintenance_execution_review (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  execution_id BIGINT NOT NULL,
  task_id BIGINT NULL,
  reviewer_id BIGINT NOT NULL,
  approved TINYINT(1) NOT NULL,
  old_status INT NOT NULL,
  new_status INT NOT NULL,
  remark TEXT,
  reviewed_at DATETIME(3) NOT NULL,
  INDEX idx_review_execution(execution_id, reviewed_at),
  INDEX idx_review_task(task_id, reviewed_at)
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 业务流转审计：告警、任务、维修执行及复核共享同一时间线
CREATE TABLE workflow_event (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  alarm_id BIGINT NULL,
  task_id BIGINT NULL,
  execution_id BIGINT NULL,
  action VARCHAR(50) NOT NULL,
  actor_id BIGINT NULL,
  old_status VARCHAR(100) NULL,
  new_status VARCHAR(100) NULL,
  remark TEXT NULL,
  occurred_at DATETIME(3) NOT NULL,
  INDEX idx_workflow_task(task_id, occurred_at),
  INDEX idx_workflow_alarm(alarm_id, occurred_at),
  INDEX idx_workflow_execution(execution_id, occurred_at)
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 维修记录表
CREATE TABLE maintenance_record (
  id BIGINT AUTO_INCREMENT COMMENT '记录ID',
  device_id BIGINT COMMENT '设备ID',
  device_code VARCHAR(100) COMMENT '设备编码',
  fault_name VARCHAR(200) COMMENT '故障名称',
  fault_description TEXT COMMENT '故障描述',
  cause_analysis TEXT COMMENT '原因分析',
  maintenance_steps TEXT COMMENT '维修步骤',
  replaced_parts TEXT COMMENT '更换零件',
  maintenance_result VARCHAR(100) COMMENT '维修结果',
  maintenance_person VARCHAR(100) COMMENT '维修人员',
  maintenance_time DATETIME COMMENT '维修时间',
  remark TEXT COMMENT '备注',
  status INT COMMENT '状态：1-已完成，2-待完善',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_maintenance_record PRIMARY KEY(id),
  CONSTRAINT fk_maintenance_record_device FOREIGN KEY(device_id) REFERENCES device(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 车间布局表
CREATE TABLE workshop_layout (
  id BIGINT AUTO_INCREMENT COMMENT '布局ID',
  workshop_name VARCHAR(100) COMMENT '车间名称',
  layout_data TEXT COMMENT '布局数据（SVG格式）',
  description TEXT COMMENT '布局描述',
  status INT COMMENT '状态：1-启用，0-禁用',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_workshop_layout PRIMARY KEY(id),
  UNIQUE KEY uk_workshop_name (workshop_name)
) CHARSET=utf8 ENGINE=InnoDB;

-- 预警阈值表
CREATE TABLE alert_threshold (
  id BIGINT AUTO_INCREMENT COMMENT '阈值ID',
  device_code VARCHAR(100) COMMENT '设备编码（可为空，用于特定设备）',
  device_type VARCHAR(100) COMMENT '设备类型（可为空，用于设备类型）',
  parameter_name VARCHAR(100) COMMENT '参数名称',
  min_value DOUBLE COMMENT '最小值',
  max_value DOUBLE COMMENT '最大值',
  warning_min_value DOUBLE COMMENT '预警最小值',
  warning_max_value DOUBLE COMMENT '预警最大值',
  unit VARCHAR(50) COMMENT '单位',
  description TEXT COMMENT '描述',
  status INT COMMENT '状态：1-启用，0-禁用',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_alert_threshold PRIMARY KEY(id),
  UNIQUE KEY uk_device_parameter (device_code, parameter_name)
) CHARSET=utf8 ENGINE=InnoDB;

-- 系统配置表
CREATE TABLE system_config (
  id BIGINT AUTO_INCREMENT COMMENT '配置ID',
  config_key VARCHAR(200) COMMENT '配置键',
  config_value TEXT COMMENT '配置值',
  config_name VARCHAR(200) COMMENT '配置名称',
  config_type VARCHAR(100) COMMENT '配置类型：ALERT-告警配置，DATA_COLLECTION-数据采集配置，SYSTEM-系统配置',
  description TEXT COMMENT '描述',
  status INT COMMENT '状态：1-启用，0-禁用',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_system_config PRIMARY KEY(id),
  UNIQUE KEY uk_config_key (config_key)
) CHARSET=utf8 ENGINE=InnoDB;

-- 插入初始数据

-- 首次管理员由应用使用 INITIAL_ADMIN_PASSWORD 创建；不在脚本中存放固定密码。

-- 设备数据
INSERT INTO device (device_code, device_name, device_type, model, workshop, status, description, create_time, update_time) VALUES
('DEV001', '注塑机A', '注塑机', 'IM-1200', '一号车间', 1, '主要用于生产塑料外壳', NOW(), NOW()),
('DEV002', '注塑机B', '注塑机', 'IM-1500', '一号车间', 1, '主要用于生产塑料零件', NOW(), NOW()),
('DEV003', '注塑机C', '注塑机', 'IM-2000', '一号车间', 1, '主要用于大型注塑件', NOW(), NOW()),
('DEV004', '冲压机A', '冲压机', 'PM-800', '二号车间', 1, '主要用于金属冲压', NOW(), NOW()),
('DEV005', '冲压机B', '冲压机', 'PM-1000', '二号车间', 1, '主要用于大型金属冲压', NOW(), NOW()),
('DEV006', '冲压机C', '冲压机', 'PM-600', '二号车间', 1, '主要用于小型零件冲压', NOW(), NOW()),
('DEV007', '数控机床A', '数控机床', 'CNC-2000', '三号车间', 1, '主要用于精密加工', NOW(), NOW()),
('DEV008', '数控机床B', '数控机床', 'CNC-1500', '三号车间', 1, '主要用于批量加工', NOW(), NOW()),
('DEV009', '数控机床C', '数控机床', 'CNC-2500', '三号车间', 1, '主要用于大型零件加工', NOW(), NOW()),
('DEV010', '包装机A', '包装机', 'PK-500', '四号车间', 1, '主要用于产品包装', NOW(), NOW()),
('DEV011', '包装机B', '包装机', 'PK-800', '四号车间', 1, '主要用于大型产品包装', NOW(), NOW()),
('DEV012', '流水线A', '流水线设备', 'APL-200', '五号车间', 1, '产品装配线', NOW(), NOW()),
('DEV013', '流水线B', '流水线设备', 'ITL-100', '五号车间', 1, '质量检测线', NOW(), NOW()),
('DEV014', '机器人A', '机器人', 'IRB-1600', '六号车间', 1, '用于焊接作业', NOW(), NOW()),
('DEV015', '机器人B', '机器人', 'IRB-1200', '六号车间', 1, '用于精密装配', NOW(), NOW()),
('DEV016', '离心泵A', '离心泵', 'CR100-20', '动力车间', 1, '用于输送液体', NOW(), NOW()),
('DEV017', '离心泵B', '离心泵', 'CR150-30', '动力车间', 1, '用于高压输送', NOW(), NOW()),
('DEV018', '空压机A', '空压机', 'GA75', '动力车间', 1, '提供压缩空气', NOW(), NOW()),
('DEV019', '空压机B', '空压机', 'GA110', '动力车间', 1, '提供高压压缩空气', NOW(), NOW()),
('DEV020', '冷却塔A', '冷却塔', 'CT-100', '动力车间', 1, '用于设备冷却', NOW(), NOW());

-- 设备历史数据（最近24小时）
SET @device_ids = (SELECT GROUP_CONCAT(id) FROM device);

-- 生成设备数据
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
  
  -- 为每个设备生成24小时的数据，每10分钟一条
  WHILE i < 20 DO
    SET device_id = i + 1;
    SET collect_time = NOW() - INTERVAL 24 HOUR;
    
    WHILE collect_time < NOW() DO
      -- 生成随机数据，模拟正常运行状态
      SET temp = 45 + RAND() * 10;
      SET press = 1.2 + RAND() * 0.3;
      SET vibr = 0.5 + RAND() * 0.2;
      SET humi = 40 + RAND() * 10;
      SET curr = 10 + RAND() * 2;
      SET volt = 220 + RAND() * 5;
      
      -- 插入数据
      INSERT INTO device_data (device_id, collect_time, temperature, pressure, vibration, humidity, current, voltage, create_time)
      VALUES (device_id, collect_time, temp, press, vibr, humi, curr, volt, NOW());
      
      -- 增加10分钟
      SET collect_time = collect_time + INTERVAL 10 MINUTE;
    END WHILE;
    
    SET i = i + 1;
  END WHILE;
END //
DELIMITER ;

-- 执行存储过程生成数据
CALL generate_device_data();

-- 删除存储过程
DROP PROCEDURE IF EXISTS generate_device_data;

-- 生成异常记录和告警
INSERT INTO anomaly_record (device_id, anomaly_time, anomaly_type, anomaly_value, normal_range, description, status, create_time, update_time) VALUES
(1, NOW() - INTERVAL 2 HOUR, '温度异常', 65.5, '45-55°C', '设备温度过高', 0, NOW(), NOW()),
(3, NOW() - INTERVAL 4 HOUR, '振动异常', 1.2, '0.5-0.7', '设备振动过大', 0, NOW(), NOW());

-- 生成告警
INSERT INTO alert (anomaly_id, alert_level, alert_time, alert_message, status, create_time, update_time) VALUES
(1, 2, NOW() - INTERVAL 2 HOUR, '注塑机A温度异常，当前温度65.5°C，超过正常范围', 0, NOW(), NOW()),
(2, 3, NOW() - INTERVAL 4 HOUR, '冲压机A振动异常，当前振动值1.2，超过正常范围', 0, NOW(), NOW());

-- 提交事务
COMMIT;
