-- 工业智能决策平台数据库脚本

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS springboot DEFAULT CHARACTER SET utf8;

USE springboot;

-- 删除已有表
DROP TABLE IF EXISTS alert;
DROP TABLE IF EXISTS anomaly_record;
DROP TABLE IF EXISTS device_data;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS tb_user;

-- 用户表
CREATE TABLE tb_user(
  id BIGINT AUTO_INCREMENT COMMENT '编号',
  username VARCHAR(100) COMMENT '用户名',
  password VARCHAR(100) COMMENT '密码',
  CONSTRAINT pk_tb_user PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 设备表
CREATE TABLE device (
  id BIGINT AUTO_INCREMENT COMMENT '设备ID',
  device_code VARCHAR(100) COMMENT '设备编码',
  device_name VARCHAR(200) COMMENT '设备名称',
  device_type VARCHAR(100) COMMENT '设备类型',
  model VARCHAR(200) COMMENT '设备型号',
  workshop VARCHAR(100) COMMENT '所属车间',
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