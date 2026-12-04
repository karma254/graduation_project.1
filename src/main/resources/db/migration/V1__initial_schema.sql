-- Initial schema for an empty database. No demo data or destructive statements.
-- Existing databases must be audited and explicitly baselined at version 1.

-- 用户表
CREATE TABLE IF NOT EXISTS tb_user(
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 设备表
CREATE TABLE IF NOT EXISTS device (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 设备数据表
CREATE TABLE IF NOT EXISTS device_data (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 异常记录表
CREATE TABLE IF NOT EXISTS anomaly_record (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 告警表
CREATE TABLE IF NOT EXISTS alert (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 设备修改申请表
CREATE TABLE IF NOT EXISTS device_modify_request (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 任务表
CREATE TABLE IF NOT EXISTS task (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 异常核实表
CREATE TABLE IF NOT EXISTS anomaly_verification (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 维修执行表
CREATE TABLE IF NOT EXISTS maintenance_execution (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 每一次复核均追加记录，旧维修记录保留原有最近一次复核字段
CREATE TABLE IF NOT EXISTS maintenance_execution_review (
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
CREATE TABLE IF NOT EXISTS workflow_event (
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
CREATE TABLE IF NOT EXISTS maintenance_record (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 车间布局表
CREATE TABLE IF NOT EXISTS workshop_layout (
  id BIGINT AUTO_INCREMENT COMMENT '布局ID',
  workshop_name VARCHAR(100) COMMENT '车间名称',
  layout_data TEXT COMMENT '布局数据（SVG格式）',
  description TEXT COMMENT '布局描述',
  status INT COMMENT '状态：1-启用，0-禁用',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_workshop_layout PRIMARY KEY(id),
  UNIQUE KEY uk_workshop_name (workshop_name)
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 预警阈值表
CREATE TABLE IF NOT EXISTS alert_threshold (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;

-- 系统配置表
CREATE TABLE IF NOT EXISTS system_config (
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
) CHARSET=utf8mb4 ENGINE=InnoDB;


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
