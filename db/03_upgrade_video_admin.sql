-- =====================================================================
-- 古诗文讲解学习网站 —— 教师视频上传 + 管理员审核系统 增量升级脚本
-- 适用：在已存在 22 张表的旧库（如原 gsw_db）上无损升级；可重复执行（幂等）
-- 用法：mysql -uroot -p gsw_db < db/03_upgrade_video_admin.sql
-- 注意：本脚本不会 DROP 任何表或清空数据
-- =====================================================================

USE gsw_db;

-- 为旧库 course 表补齐审核字段（纯单语句动态 SQL，不依赖 DELIMITER，兼容 mysql CLI 与 JDBC）
SET @col_audit := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'audit_status');
SET @sql := IF(@col_audit = 0, 'ALTER TABLE course ADD COLUMN audit_status VARCHAR(12) NOT NULL DEFAULT ''PENDING'' COMMENT ''审核状态 PENDING/APPROVED/REJECTED'' AFTER status', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_remark := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'audit_remark');
SET @sql := IF(@col_remark = 0, 'ALTER TABLE course ADD COLUMN audit_remark VARCHAR(255) DEFAULT NULL COMMENT ''审核意见（驳回原因等）'' AFTER audit_status', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_by := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'audited_by');
SET @sql := IF(@col_by = 0, 'ALTER TABLE course ADD COLUMN audited_by BIGINT DEFAULT NULL COMMENT ''审核管理员用户ID'' AFTER audit_remark', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'audited_at');
SET @sql := IF(@col_at = 0, 'ALTER TABLE course ADD COLUMN audited_at DATETIME DEFAULT NULL COMMENT ''最近审核时间'' AFTER audited_by', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_audit := (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'course' AND index_name = 'idx_status_audit');
SET @sql := IF(@idx_audit = 0, 'ALTER TABLE course ADD INDEX idx_status_audit (status, audit_status)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 存量已存在的课程保留原有可见性（视为审核通过）；新建/修改的课程默认 PENDING
UPDATE course SET audit_status = 'APPROVED', audit_remark = '存量课程迁移默认通过'
WHERE audit_remark IS NULL AND audit_status = 'PENDING';

-- 初始化敏感词库（若为空则写入基础词）
INSERT IGNORE INTO sensitive_word (word, level) VALUES
('傻逼', 1), ('傻X', 1), ('妈的', 1), ('脑残', 1), ('垃圾广告', 1),
('赌博网站', 2), ('钓鱼网站', 2), ('非法集资', 2);

SELECT '课程审核字段与敏感词升级完成' AS msg;
