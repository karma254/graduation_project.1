-- CREATE DATABASE springboot DEFAULT CHARACTER SET utf8;

DROP TABLE IF EXISTS tb_user;
DROP TABLE IF EXISTS tb_goods;

-- 用户表
CREATE TABLE tb_user(
  id BIGINT AUTO_INCREMENT COMMENT '编号',
  username VARCHAR(100) COMMENT '用户名',
  password VARCHAR(100) COMMENT '密码',
  CONSTRAINT pk_sys_user PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 用户账号由应用或管理员创建，不在示例脚本内写入固定口令。

-- 商品表
CREATE TABLE tb_goods(
  id BIGINT AUTO_INCREMENT COMMENT '编号',
  title VARCHAR(1000) COMMENT '商品标题',
  price VARCHAR(100) COMMENT '商品价格',
  image VARCHAR(1000) COMMENT '商品图片',
  brand VARCHAR(100) COMMENT '商品品牌',
  CONSTRAINT pk_sys_user PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;

-- 告警表
CREATE TABLE tb_alert(
  id BIGINT AUTO_INCREMENT COMMENT '编号',
  anomaly_id BIGINT COMMENT '异常ID',
  alert_level INTEGER COMMENT '告警级别',
  alert_time DATETIME COMMENT '告警时间',
  alert_message VARCHAR(255) COMMENT '告警信息',
  status INTEGER COMMENT '状态',
  handler VARCHAR(100) COMMENT '处理人',
  handle_time DATETIME COMMENT '处理时间',
  handle_remark VARCHAR(255) COMMENT '处理备注',
  create_time DATETIME COMMENT '创建时间',
  update_time DATETIME COMMENT '更新时间',
  CONSTRAINT pk_tb_alert PRIMARY KEY(id)
) CHARSET=utf8 ENGINE=InnoDB;
