CREATE DATABASE IF NOT EXISTS pill_detection_db
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE pill_detection_db;

CREATE TABLE IF NOT EXISTS `llm_chat_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '对话ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `detect_record_id` bigint DEFAULT NULL COMMENT '关联检测记录ID',
  `user_question` text COLLATE utf8mb4_unicode_ci COMMENT '用户问题',
  `llm_answer` text COLLATE utf8mb4_unicode_ci COMMENT '大模型回复',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '对话时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='大模型对话记录表';

CREATE TABLE IF NOT EXISTS `pill_daily_stat` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '统计ID',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `total_detect` int DEFAULT '0' COMMENT '当日总检测数',
  `total_good` int DEFAULT '0' COMMENT '当日合格数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `line_id` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '产线ID',
  `total_contamination` int DEFAULT NULL COMMENT '总污染数',
  `total_crack` int DEFAULT NULL COMMENT '总损坏数',
  `total_bulge` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '总突起数',
  `total_deficiency` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '总缺失数',
  `total_stab` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '总突刺数',
  PRIMARY KEY (`id`),
  KEY `idx_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日检测统计表';

CREATE TABLE IF NOT EXISTS `pill_detect_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `user_id` bigint NOT NULL COMMENT '操作用户ID',
  `detect_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'image' COMMENT '检测类型 image-图片 video-视频',
  `file_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件路径',
  `qualified_rate` decimal(5,2) DEFAULT NULL COMMENT '置信度',
  `detect_result` text COLLATE utf8mb4_unicode_ci COMMENT '检测结果详情',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '检测时间',
  `bbox` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '检测目标坐标 [x1,y1,x2,y2]',
  `line_id` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '产线信息',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药丸检测记录表';

CREATE TABLE IF NOT EXISTS `pill_inventory` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '库存ID',
  `pill_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '药品名称',
  `stock_num` int DEFAULT '0' COMMENT '库存数量',
  `status` tinyint DEFAULT '1' COMMENT '状态 1-正常 0-缺货',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pill_name` (`pill_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品库存表';

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '账号',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
  `role` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'user' COMMENT '角色 admin-管理员 user-普通用户',
  `status` tinyint DEFAULT '1' COMMENT '状态 1-正常 0-禁用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  KEY `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';
