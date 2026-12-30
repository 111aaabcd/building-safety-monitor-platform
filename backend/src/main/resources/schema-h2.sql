DROP TABLE IF EXISTS spray_system;
DROP TABLE IF EXISTS spray_task;
DROP TABLE IF EXISTS environment_value;
DROP TABLE IF EXISTS environment_monitor_point;
DROP VIEW IF EXISTS equipment_assets;
DROP VIEW IF EXISTS equipment_location;
DROP TABLE IF EXISTS ai_alert;
DROP TABLE IF EXISTS video_process_task;
DROP TABLE IF EXISTS monitor_point_alert;
DROP TABLE IF EXISTS tower_work;
DROP TABLE IF EXISTS tower_data;
DROP TABLE IF EXISTS tower_info;
DROP TABLE IF EXISTS elevator_work;
DROP TABLE IF EXISTS elevator_data;
DROP TABLE IF EXISTS elevator_info;
DROP TABLE IF EXISTS device_camera;
DROP TABLE IF EXISTS camera;
DROP TABLE IF EXISTS alarm_handle_record;
DROP TABLE IF EXISTS alarm;
DROP TABLE IF EXISTS monitor_data;
DROP TABLE IF EXISTS device_online_record;
DROP TABLE IF EXISTS monitor_point;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS device_type;
DROP TABLE IF EXISTS device_location;
DROP TABLE IF EXISTS admin_user;

CREATE TABLE admin_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  real_name VARCHAR(50),
  role VARCHAR(30) NOT NULL DEFAULT 'SAFETY',
  phone VARCHAR(20),
  status INT NOT NULL DEFAULT 1,
  last_login_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE device_location (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  location_code VARCHAR(50),
  address VARCHAR(255),
  sort_no INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE device_type (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  type_code VARCHAR(50),
  icon VARCHAR(50),
  description VARCHAR(255),
  sort_no INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE device (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  device_code VARCHAR(64) NOT NULL UNIQUE,
  device_name VARCHAR(100) NOT NULL,
  location_id BIGINT,
  type_id BIGINT,
  model VARCHAR(64),
  ip_address VARCHAR(64),
  status VARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
  install_time TIMESTAMP,
  last_online_time TIMESTAMP,
  remark VARCHAR(255),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 任务 3-1 设备资产/位置兼容视图：底层数据仍由 device / device_location 维护，保证与设备管理模块一致
CREATE OR REPLACE VIEW equipment_assets AS
SELECT id AS asset_id, device_name AS asset_name, device_code AS asset_code,
       location_id, type_id, status, create_time
FROM device;

CREATE OR REPLACE VIEW equipment_location AS
SELECT id AS location_id, name AS location_name
FROM device_location;

CREATE TABLE monitor_point (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  point_code VARCHAR(64) NOT NULL UNIQUE,
  point_name VARCHAR(100) NOT NULL,
  device_id BIGINT NOT NULL,
  metric_code VARCHAR(50) NOT NULL,
  metric_name VARCHAR(100) NOT NULL,
  unit VARCHAR(30),
  threshold_min DECIMAL(12,2),
  threshold_max DECIMAL(12,2),
  alarm_level VARCHAR(20) DEFAULT 'MEDIUM',
  enabled INT DEFAULT 1,
  remark VARCHAR(255),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE device_online_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  device_id BIGINT NOT NULL,
  device_code VARCHAR(64) NOT NULL,
  event_type VARCHAR(20) NOT NULL,
  event_time TIMESTAMP NOT NULL,
  source VARCHAR(20) DEFAULT 'SYSTEM',
  message VARCHAR(255),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE monitor_data (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  device_id BIGINT NOT NULL,
  device_code VARCHAR(64),
  point_id BIGINT,
  point_code VARCHAR(64),
  metric_code VARCHAR(50),
  metric_value DECIMAL(16,4),
  unit VARCHAR(30),
  collect_time TIMESTAMP NOT NULL,
  alarm_flag INT DEFAULT 0,
  alarm_id BIGINT,
  raw_message VARCHAR(500),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE alarm (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  alarm_no VARCHAR(40) NOT NULL UNIQUE,
  device_id BIGINT,
  device_code VARCHAR(64),
  point_id BIGINT,
  point_code VARCHAR(64),
  metric_code VARCHAR(50),
  metric_name VARCHAR(100),
  alarm_level VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
  alarm_value DECIMAL(16,4),
  threshold_desc VARCHAR(120),
  alarm_title VARCHAR(200),
  alarm_content VARCHAR(500),
  alarm_time TIMESTAMP NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  merge_count INT DEFAULT 1,
  first_alarm_time TIMESTAMP,
  last_alarm_time TIMESTAMP,
  handler VARCHAR(50),
  handle_time TIMESTAMP,
  handle_remark VARCHAR(500),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE alarm_handle_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  alarm_id BIGINT NOT NULL,
  alarm_no VARCHAR(40),
  handle_type VARCHAR(20) NOT NULL,
  handle_desc VARCHAR(500),
  handler VARCHAR(50),
  handle_time TIMESTAMP NOT NULL,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE device_camera (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  asset_id BIGINT NOT NULL UNIQUE,
  status VARCHAR(2) DEFAULT '0',
  is_enable VARCHAR(2) DEFAULT '1',
  wvp_open_url VARCHAR(500),
  ai_monitor_type VARCHAR(100),
  sort INT DEFAULT 0,
  remark VARCHAR(255)
);

CREATE TABLE camera (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  camera_code VARCHAR(64) NOT NULL UNIQUE,
  camera_name VARCHAR(100) NOT NULL,
  location_id BIGINT,
  device_id BIGINT,
  stream_url VARCHAR(500),
  snapshot_url VARCHAR(500),
  protocol VARCHAR(20) DEFAULT 'RTSP',
  status VARCHAR(20) DEFAULT 'OFFLINE',
  ai_enabled INT DEFAULT 1,
  last_frame_time TIMESTAMP,
  remark VARCHAR(255),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE video_process_task (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  task_no VARCHAR(50) NOT NULL UNIQUE,
  camera_id BIGINT NOT NULL,
  job_type VARCHAR(30) NOT NULL,
  status VARCHAR(20) NOT NULL,
  frame_path VARCHAR(500),
  ai_result VARCHAR(2000),
  message VARCHAR(500),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  finish_time TIMESTAMP
);

-- 任务 3-3 AI 图片识别报警记录
CREATE TABLE ai_alert (
  id INT AUTO_INCREMENT PRIMARY KEY,
  alert_time TIMESTAMP NOT NULL,
  alert_type VARCHAR(100),
  alert_content VARCHAR(1000),
  alert_img VARCHAR(255),
  alert_status VARCHAR(10) DEFAULT '1',
  handle_by VARCHAR(50),
  handle_content VARCHAR(1000),
  handle_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_user_id BIGINT,
  equipment_id BIGINT
);

-- 任务 4-1 塔吊基础信息 / 实时数据 / 作业记录
CREATE TABLE tower_info (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_id INT NOT NULL UNIQUE,
  forward_arm_length DOUBLE,
  backward_arm_length DOUBLE,
  max_height DOUBLE,
  rated_load DOUBLE,
  max_load DOUBLE,
  rated_moment DOUBLE
);

CREATE TABLE tower_data (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_id INT NOT NULL,
  monitor_time TIMESTAMP NOT NULL,
  weight FLOAT,
  amplitude FLOAT,
  obliguity FLOAT,
  wind_speed FLOAT,
  moment FLOAT,
  height FLOAT,
  rotation FLOAT
);
CREATE INDEX idx_tower_data_asset_time ON tower_data(asset_id, monitor_time);

CREATE TABLE tower_work (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_id INT NOT NULL,
  start_time TIMESTAMP,
  end_time TIMESTAMP,
  remarks VARCHAR(500),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  lifting_point_height FLOAT,
  lifting_point_height_unload FLOAT,
  lifting_point_radius FLOAT,
  lifting_point_radius_unload FLOAT,
  start_angle DOUBLE,
  end_angle DOUBLE,
  max_percent DOUBLE,
  max_wind_speed DOUBLE,
  weight DOUBLE,
  min_radius DOUBLE,
  max_radius DOUBLE,
  min_height DOUBLE,
  max_height DOUBLE,
  max_load DOUBLE
);
CREATE INDEX idx_tower_work_asset_time ON tower_work(asset_id, start_time);

-- 任务 4-1 升降机基础信息 / 实时数据 / 作业记录
CREATE TABLE elevator_info (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_id INT NOT NULL UNIQUE,
  rated_weight DOUBLE,
  basic_height DOUBLE,
  ascending_speed DOUBLE,
  rated_load INT,
  cabin_size DOUBLE,
  max_ascending_height DOUBLE
);

CREATE TABLE elevator_data (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_id INT NOT NULL,
  monitor_time TIMESTAMP NOT NULL,
  before_lock VARCHAR(10),
  after_lock VARCHAR(10),
  x_angle DOUBLE,
  y_angle DOUBLE,
  height DOUBLE,
  speed DOUBLE,
  weight DOUBLE,
  weight_percent DOUBLE,
  start_height DOUBLE,
  end_height DOUBLE,
  avg_speed DOUBLE,
  lifting_direction VARCHAR(10),
  warning_state VARCHAR(10),
  number_of_people INT,
  wind DOUBLE
);
CREATE INDEX idx_elevator_data_asset_time ON elevator_data(asset_id, monitor_time);

CREATE TABLE elevator_work (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_id INT NOT NULL,
  start_time TIMESTAMP,
  end_time TIMESTAMP,
  weight DOUBLE,
  remarks VARCHAR(500),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  number_of_people INT,
  start_floor INT,
  end_floor INT,
  wind DOUBLE,
  speed DOUBLE,
  angle DOUBLE,
  angle_y DOUBLE,
  start_height DOUBLE,
  end_height DOUBLE,
  height DOUBLE,
  direction VARCHAR(10)
);
CREATE INDEX idx_elevator_work_asset_time ON elevator_work(asset_id, start_time);

-- 任务 4-2/4-3/4-4 危大设备预警/报警记录
CREATE TABLE monitor_point_alert (
  id INT AUTO_INCREMENT PRIMARY KEY,
  equipment_id INT NOT NULL,
  monitor_point_id INT,
  alert_type VARCHAR(2) DEFAULT '0',
  content VARCHAR(200),
  monitor_alert_type VARCHAR(10),
  monitor_data VARCHAR(500),
  monitor_log VARCHAR(4000),
  recovery_data VARCHAR(500),
  recovery_time TIMESTAMP,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_mpa_equipment_time ON monitor_point_alert(equipment_id, create_time);

-- ================= 任务 5：环境监测与自动喷淋 =================

-- 任务 5-1 环境监测点设置（固定 7 个监测项，阈值与喷淋联动配置可更新）
CREATE TABLE environment_monitor_point (
  id INT AUTO_INCREMENT PRIMARY KEY,
  point_code VARCHAR(50) NOT NULL UNIQUE,
  point_name VARCHAR(100) NOT NULL,
  device_code VARCHAR(64),
  unit VARCHAR(32),
  alarm_upper DECIMAL(12, 2),
  alarm_lower DECIMAL(12, 2),
  warn_upper DECIMAL(12, 2),
  warn_lower DECIMAL(12, 2),
  is_spray_system VARCHAR(2) DEFAULT '0',
  start_spray_value DOUBLE,
  close_spray_value DOUBLE,
  update_time TIMESTAMP,
  update_user_id BIGINT
);
CREATE INDEX idx_emp_code ON environment_monitor_point(point_code);

-- 任务 5-1 环境监测值（real_time 实时 / hour_time 每小时统计 / day_time 每日统计）
CREATE TABLE environment_value (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  monitor_point_code VARCHAR(50) NOT NULL,
  asset_id INT,
  value DOUBLE NOT NULL,
  monitor_time TIMESTAMP NOT NULL,
  date_type VARCHAR(20) NOT NULL,
  max_value DOUBLE,
  min_value DOUBLE,
  avg_value DOUBLE
);
CREATE INDEX idx_ev_point_type_time ON environment_value(monitor_point_code, date_type, monitor_time);

-- 任务 5-3 自动喷淋执行记录
CREATE TABLE spray_system (
  id INT AUTO_INCREMENT PRIMARY KEY,
  monitor_point_id INT,
  location_id INT,
  equipment_id INT,
  trigger_type VARCHAR(2),
  operation_type VARCHAR(2),
  operation_reason VARCHAR(500),
  operation_time TIMESTAMP
);
CREATE INDEX idx_spray_system_time ON spray_system(operation_time);

-- 任务 5-3 喷淋定期任务配置
CREATE TABLE spray_task (
  id INT AUTO_INCREMENT PRIMARY KEY,
  task_name VARCHAR(100) NOT NULL,
  start_time TIMESTAMP NOT NULL,
  next_time TIMESTAMP,
  duration INT NOT NULL,
  cycle INT NOT NULL,
  location_id INT NOT NULL,
  cycle_unit VARCHAR(20) NOT NULL,
  is_enable VARCHAR(2) NOT NULL DEFAULT '0',
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_spray_task_next ON spray_task(is_enable, next_time);