-- =====================================================================
-- 红线整改与缺陷修复 增量升级脚本（幂等，可重复执行）
-- 适用：已执行 01_create.sql / 02_data.sql（及可选 03 脚本）的存量数据库 gsw_db
-- 执行：mysql -uroot -p gsw_db < 04_upgrade_redlines.sql
-- 说明：不使用存储过程与 DELIMITER，兼容 mysql CLI 与 JDBC 逐条执行
-- =====================================================================

USE gsw_db;

-- 1. sys_user 增加教材版本、学习目标字段（配合注册表单 select / textarea 七类组件）
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'textbook_edition');
SET @sql := IF(@col = 0,
  'ALTER TABLE sys_user ADD COLUMN textbook_edition VARCHAR(32) DEFAULT NULL COMMENT ''教材版本（如部编版）'' AFTER stage',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'study_goal');
SET @sql := IF(@col = 0,
  'ALTER TABLE sys_user ADD COLUMN study_goal VARCHAR(500) DEFAULT NULL COMMENT ''学习目标（敏感词过滤后入库）'' AFTER textbook_edition',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. answer_record 防止同一交卷批次重复写入同一题（配合一次性 formToken 幂等）
--    先去重历史脏数据（若存在同一 paper_no + question_id 多条记录，仅保留最小 id）
DELETE ar1 FROM answer_record ar1
INNER JOIN answer_record ar2
  ON ar1.paper_no = ar2.paper_no
 AND ar1.question_id = ar2.question_id
 AND ar1.id > ar2.id;

SET @idx := (SELECT COUNT(*) FROM information_schema.STATISTICS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'answer_record' AND INDEX_NAME = 'uk_paper_question');
SET @sql := IF(@idx = 0,
  'ALTER TABLE answer_record ADD UNIQUE KEY uk_paper_question (paper_no, question_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
