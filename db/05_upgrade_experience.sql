-- =====================================================================
-- 学习体验与亮点功能 V4 增量升级脚本（幂等，可重复执行）
-- 适用：已执行 01/02（及 03、04）脚本的存量数据库 gsw_db
-- 执行：mysql -uroot -p gsw_db < 05_upgrade_experience.sql
-- =====================================================================

USE gsw_db;

-- 1. answer_record 增加教师简答题批阅字段（essay_score 为 NULL 表示待批阅，0–20 表示已批阅）
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'answer_record' AND COLUMN_NAME = 'essay_score');
SET @sql := IF(@col = 0,
  'ALTER TABLE answer_record ADD COLUMN essay_score INT DEFAULT NULL COMMENT ''简答题教师批阅得分 0-20，NULL 为待批阅'' AFTER cost_seconds',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'answer_record' AND COLUMN_NAME = 'teacher_comment');
SET @sql := IF(@col = 0,
  'ALTER TABLE answer_record ADD COLUMN teacher_comment VARCHAR(500) DEFAULT NULL COMMENT ''教师评语（已做敏感词清洗）'' AFTER essay_score',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'answer_record' AND COLUMN_NAME = 'graded_by');
SET @sql := IF(@col = 0,
  'ALTER TABLE answer_record ADD COLUMN graded_by BIGINT DEFAULT NULL COMMENT ''批阅教师用户 ID'' AFTER teacher_comment',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'answer_record' AND COLUMN_NAME = 'graded_at');
SET @sql := IF(@col = 0,
  'ALTER TABLE answer_record ADD COLUMN graded_at DATETIME DEFAULT NULL COMMENT ''批阅时间'' AFTER graded_by',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 背诵目标计划表（目标篇目 + 截止日期）
CREATE TABLE IF NOT EXISTS study_plan (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT NOT NULL COMMENT '用户 ID',
  poem_id     INT NOT NULL COMMENT '诗文 ID',
  target_date DATE NOT NULL COMMENT '目标完成日期',
  status      VARCHAR(16) NOT NULL DEFAULT 'DOING' COMMENT 'DOING 进行中 / DONE 已背熟',
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME DEFAULT NULL,
  KEY idx_user_status_date (user_id, status, target_date),
  KEY idx_poem (poem_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='背诵目标计划';

-- 3. 每日学习活跃统计表（用于个人中心 12 周热力图与连续学习天数）
CREATE TABLE IF NOT EXISTS learning_daily (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id         BIGINT NOT NULL,
  stat_date       DATE NOT NULL,
  learned_seconds INT NOT NULL DEFAULT 0 COMMENT '当日新增有效学习秒数（仅交卷等确定时长累加）',
  touch_count     INT NOT NULL DEFAULT 0 COMMENT '当日有效学习互动次数（句进度/交卷/课程播放）',
  UNIQUE KEY uk_user_date (user_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日学习活跃记录';

-- 回填历史答题记录对应的活跃日期，让老用户热力图立即可看（幂等：仅对尚不存在的日期插入）
INSERT INTO learning_daily (user_id, stat_date, touch_count)
SELECT ar.user_id, DATE(ar.created_at) AS stat_date, COUNT(*) AS cnt
FROM answer_record ar
WHERE ar.user_id IS NOT NULL
GROUP BY ar.user_id, DATE(ar.created_at)
ON DUPLICATE KEY UPDATE touch_count = GREATEST(touch_count, VALUES(touch_count));
