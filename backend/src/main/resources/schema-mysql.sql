CREATE DATABASE IF NOT EXISTS safety_taskbook DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE safety_taskbook;

CREATE TABLE IF NOT EXISTS admin_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  real_name VARCHAR(50),
  role VARCHAR(30) NOT NULL DEFAULT 'SAFETY',
  phone VARCHAR(20),
  status INT NOT NULL DEFAULT 1,
  last_login_time DATETIME,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS device_location (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  location_code VARCHAR(50),
  address VARCHAR(255),
  sort_no INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS device_type (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  type_code VARCHAR(50),
  icon VARCHAR(50),
  description VARCHAR(255),
  sort_no INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS device (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_code VARCHAR(64) NOT NULL UNIQUE,
  device_name VARCHAR(100) NOT NULL,
  location_id BIGINT,
  type_id BIGINT,
  model VARCHAR(64),
  ip_address VARCHAR(64),
  status VARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
  install_time DATETIME,
  last_online_time DATETIME,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_device_location (location_id),
  INDEX idx_device_type (type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS monitor_point (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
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
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_point_device (device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS device_online_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  device_code VARCHAR(64) NOT NULL,
  event_type VARCHAR(20) NOT NULL,
  event_time DATETIME NOT NULL,
  source VARCHAR(20) DEFAULT 'SYSTEM',
  message VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_online_device (device_id, event_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS monitor_data (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  device_code VARCHAR(64),
  point_id BIGINT,
  point_code VARCHAR(64),
  metric_code VARCHAR(50),
  metric_value DECIMAL(16,4),
  unit VARCHAR(30),
  collect_time DATETIME NOT NULL,
  alarm_flag INT DEFAULT 0,
  alarm_id BIGINT,
  raw_message VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_data_device_time (device_id, collect_time),
  INDEX idx_data_point_time (point_id, collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS alarm (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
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
  alarm_time DATETIME NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  merge_count INT DEFAULT 1,
  first_alarm_time DATETIME,
  last_alarm_time DATETIME,
  handler VARCHAR(50),
  handle_time DATETIME,
  handle_remark VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_alarm_status_time (status, alarm_time),
  INDEX idx_alarm_point (point_id, metric_code, last_alarm_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS alarm_handle_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  alarm_id BIGINT NOT NULL,
  alarm_no VARCHAR(40),
  handle_type VARCHAR(20) NOT NULL,
  handle_desc VARCHAR(500),
  handler VARCHAR(50),
  handle_time DATETIME NOT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_handle_alarm (alarm_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS device_camera (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  asset_id BIGINT NOT NULL UNIQUE COMMENT '设备资产ID，对应device.id',
  status VARCHAR(2) DEFAULT '0' COMMENT '在线状态：1在线，0离线',
  is_enable VARCHAR(2) DEFAULT '1' COMMENT '启用状态：1启用，0禁用',
  wvp_open_url VARCHAR(500) COMMENT 'WVP视频播放地址',
  ai_monitor_type VARCHAR(100) COMMENT 'AI监测类型，多个以逗号分隔',
  sort INT DEFAULT 0 COMMENT '排序序号',
  remark VARCHAR(255) COMMENT '备注',
  INDEX idx_device_camera_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='摄像头设备表（任务3-1）';

CREATE TABLE IF NOT EXISTS camera (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  camera_code VARCHAR(64) NOT NULL UNIQUE,
  camera_name VARCHAR(100) NOT NULL,
  location_id BIGINT,
  device_id BIGINT,
  stream_url VARCHAR(500),
  snapshot_url VARCHAR(500),
  protocol VARCHAR(20) DEFAULT 'RTSP',
  status VARCHAR(20) DEFAULT 'OFFLINE',
  ai_enabled INT DEFAULT 1,
  last_frame_time DATETIME,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS video_process_task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_no VARCHAR(50) NOT NULL UNIQUE,
  camera_id BIGINT NOT NULL,
  job_type VARCHAR(30) NOT NULL,
  status VARCHAR(20) NOT NULL,
  frame_path VARCHAR(500),
  ai_result VARCHAR(2000),
  message VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  finish_time DATETIME,
  INDEX idx_task_camera (camera_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 任务 3-3 AI 图片识别报警记录
CREATE TABLE IF NOT EXISTS ai_alert (
  id INT PRIMARY KEY AUTO_INCREMENT,
  alert_time DATETIME NOT NULL COMMENT '报警时间',
  alert_type VARCHAR(100) COMMENT '报警类型，多个用逗号分隔',
  alert_content VARCHAR(1000) COMMENT '报警内容，多个用逗号分隔',
  alert_img VARCHAR(255) COMMENT '报警重绘图片文件名',
  alert_status VARCHAR(10) DEFAULT '1' COMMENT '1未处置 2处置中 3已处置',
  handle_by VARCHAR(50) COMMENT '处置人',
  handle_content VARCHAR(1000) COMMENT '处置内容',
  handle_time DATETIME COMMENT '处置时间',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  update_user_id BIGINT COMMENT '更新人ID',
  equipment_id BIGINT COMMENT '设备资产ID，对应device.id',
  INDEX idx_ai_alert_time (alert_time),
  INDEX idx_ai_alert_equipment (equipment_id),
  INDEX idx_ai_alert_status (alert_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI图片识别报警表（任务3-3）';

-- 任务 3-1 设备资产/位置兼容视图：底层数据由 device / device_location 维护
CREATE OR REPLACE VIEW equipment_assets AS
SELECT id AS asset_id, device_name AS asset_name, device_code AS asset_code,
       location_id, type_id, status, create_time
FROM device;

CREATE OR REPLACE VIEW equipment_location AS
SELECT id AS location_id, name AS location_name
FROM device_location;

-- 任务 4-1 塔吊基础信息 / 实时数据 / 作业记录
CREATE TABLE IF NOT EXISTS tower_info (
  id INT PRIMARY KEY AUTO_INCREMENT,
  asset_id INT NOT NULL UNIQUE COMMENT '设备资产ID，对应device.id',
  forward_arm_length DOUBLE COMMENT '前向臂长(m)',
  backward_arm_length DOUBLE COMMENT '后向臂长(m)',
  max_height DOUBLE COMMENT '最大吊高(m)',
  rated_load DOUBLE COMMENT '额定吊重(t)',
  max_load DOUBLE COMMENT '最大吊重(t)',
  rated_moment DOUBLE COMMENT '额定力矩(t·m)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='塔吊基础信息（任务4-1）';

CREATE TABLE IF NOT EXISTS tower_data (
  id INT PRIMARY KEY AUTO_INCREMENT,
  asset_id INT NOT NULL,
  monitor_time DATETIME NOT NULL,
  weight FLOAT COMMENT '吊重(t)',
  amplitude FLOAT COMMENT '幅度(m)',
  obliguity FLOAT COMMENT '倾角(°)',
  wind_speed FLOAT COMMENT '风速(m/s)',
  moment FLOAT COMMENT '力矩(t·m)',
  height FLOAT COMMENT '高度(m)',
  rotation FLOAT COMMENT '转角(°)',
  INDEX idx_tower_data_asset_time (asset_id, monitor_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='塔吊实时数据（任务4-1/4-2）';

CREATE TABLE IF NOT EXISTS tower_work (
  id INT PRIMARY KEY AUTO_INCREMENT,
  asset_id INT NOT NULL,
  start_time DATETIME,
  end_time DATETIME,
  remarks VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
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
  max_load DOUBLE,
  INDEX idx_tower_work_asset_time (asset_id, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='塔吊作业记录（任务4-1/4-2）';

-- 任务 4-1 升降机基础信息 / 实时数据 / 作业记录
CREATE TABLE IF NOT EXISTS elevator_info (
  id INT PRIMARY KEY AUTO_INCREMENT,
  asset_id INT NOT NULL UNIQUE COMMENT '设备资产ID，对应device.id',
  rated_weight DOUBLE COMMENT '额定重量(t)',
  basic_height DOUBLE COMMENT '基本高度(m)',
  ascending_speed DOUBLE COMMENT '起升速度(m/s)',
  rated_load INT COMMENT '额定载重人数',
  cabin_size DOUBLE COMMENT '吊笼尺寸',
  max_ascending_height DOUBLE COMMENT '最大起升高度(m)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='升降机基础信息（任务4-1）';

CREATE TABLE IF NOT EXISTS elevator_data (
  id INT PRIMARY KEY AUTO_INCREMENT,
  asset_id INT NOT NULL,
  monitor_time DATETIME NOT NULL,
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
  wind DOUBLE,
  INDEX idx_elevator_data_asset_time (asset_id, monitor_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='升降机实时数据（任务4-1/4-3）';

CREATE TABLE IF NOT EXISTS elevator_work (
  id INT PRIMARY KEY AUTO_INCREMENT,
  asset_id INT NOT NULL,
  start_time DATETIME,
  end_time DATETIME,
  weight DOUBLE,
  remarks VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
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
  direction VARCHAR(10),
  INDEX idx_elevator_work_asset_time (asset_id, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='升降机作业记录（任务4-1/4-3）';

-- 任务 4-2/4-3/4-4 危大设备预警/报警记录
CREATE TABLE IF NOT EXISTS monitor_point_alert (
  id INT PRIMARY KEY AUTO_INCREMENT,
  equipment_id INT NOT NULL COMMENT '设备资产ID，对应device.id',
  monitor_point_id INT COMMENT '环境监测点ID（任务5-2），对应environment_monitor_point.id',
  alert_type VARCHAR(2) DEFAULT '0' COMMENT '0预警 1报警',
  content VARCHAR(200) COMMENT '报警类型/内容',
  monitor_alert_type VARCHAR(10) COMMENT '2塔吊 3升降机 1通用监测点',
  monitor_data VARCHAR(500),
  monitor_log TEXT,
  recovery_data VARCHAR(500),
  recovery_time DATETIME,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_mpa_equipment_time (equipment_id, create_time),
  INDEX idx_mpa_type_time (alert_type, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='危大设备预警/报警记录（任务4）';

-- ================= 任务 5：环境监测与自动喷淋 =================

-- 任务 5-1 环境监测点设置（固定 7 个监测项，阈值与喷淋联动配置可更新）
CREATE TABLE IF NOT EXISTS environment_monitor_point (
  id INT PRIMARY KEY AUTO_INCREMENT,
  point_code VARCHAR(50) NOT NULL UNIQUE COMMENT '监测点编号：temp/humidity/wind/noise/tsp/pm10/pm25',
  point_name VARCHAR(100) NOT NULL COMMENT '监测点名称',
  device_code VARCHAR(64) COMMENT '关联设备编码',
  unit VARCHAR(32) COMMENT '监测指标单位',
  alarm_upper DECIMAL(12, 2) COMMENT '报警上限阀值',
  alarm_lower DECIMAL(12, 2) COMMENT '报警下限阀值',
  warn_upper DECIMAL(12, 2) COMMENT '预警上限',
  warn_lower DECIMAL(12, 2) COMMENT '预警下限',
  is_spray_system VARCHAR(2) DEFAULT '0' COMMENT '是否关联喷淋联动 0否 1是（任务5-4）',
  start_spray_value DOUBLE COMMENT '开启喷淋的监测值上限（任务5-4）',
  close_spray_value DOUBLE COMMENT '关闭喷淋的监测值下限（任务5-4）',
  update_time DATETIME COMMENT '最后更新时间',
  update_user_id BIGINT COMMENT '最后更新人员ID',
  INDEX idx_emp_code (point_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='环境监测点设置（任务5-1）';

-- 任务 5-1 环境监测值（real_time 实时 / hour_time 每小时统计 / day_time 每日统计）
CREATE TABLE IF NOT EXISTS environment_value (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  monitor_point_code VARCHAR(50) NOT NULL COMMENT '监测点编码',
  asset_id INT COMMENT '监测设备ID，对应device.id',
  value DOUBLE NOT NULL COMMENT '监测值',
  monitor_time DATETIME NOT NULL COMMENT '监测时间',
  date_type VARCHAR(20) NOT NULL COMMENT 'real_time/hour_time/day_time',
  max_value DOUBLE COMMENT '统计周期内最大值',
  min_value DOUBLE COMMENT '统计周期内最小值',
  avg_value DOUBLE COMMENT '统计周期内平均值',
  INDEX idx_ev_point_type_time (monitor_point_code, date_type, monitor_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='环境监测值（任务5-1）';

-- 任务 5-3 自动喷淋执行记录
CREATE TABLE IF NOT EXISTS spray_system (
  id INT PRIMARY KEY AUTO_INCREMENT,
  monitor_point_id INT COMMENT '关联环境监测点ID',
  location_id INT COMMENT '设备安装位置ID',
  equipment_id INT COMMENT '关联喷淋设备ID（device.id）',
  trigger_type VARCHAR(2) COMMENT '1 监测点触发 2 喷淋任务触发',
  operation_type VARCHAR(2) COMMENT '1 启动 0 关闭 2 操作异常',
  operation_reason VARCHAR(500) COMMENT '操作原因',
  operation_time DATETIME COMMENT '操作时间',
  INDEX idx_spray_system_time (operation_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自动喷淋执行记录（任务5-3）';

-- 任务 5-3 喷淋定期任务配置
CREATE TABLE IF NOT EXISTS spray_task (
  id INT PRIMARY KEY AUTO_INCREMENT,
  task_name VARCHAR(100) NOT NULL COMMENT '任务名称',
  start_time DATETIME NOT NULL COMMENT '首次启动时间',
  next_time DATETIME COMMENT '下次执行时间',
  duration INT NOT NULL COMMENT '喷淋时长（分钟）',
  cycle INT NOT NULL COMMENT '执行周期',
  location_id INT NOT NULL COMMENT '位置ID',
  cycle_unit VARCHAR(20) NOT NULL COMMENT '周期单位 MINUTES/HOURS/DAYS/WEEKS/MONTHS',
  is_enable VARCHAR(2) NOT NULL DEFAULT '0' COMMENT '0 禁用 1 启用',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_spray_task_next (is_enable, next_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='喷淋定期任务配置（任务5-3）';