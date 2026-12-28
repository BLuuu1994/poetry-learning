-- =====================================================================
-- 古诗文讲解学习网站 —— 建库建表脚本（22 张表）
-- 数据库: gsw_db (utf8mb4 / utf8mb4_general_ci)
-- 执行:   mysql -uroot -p你的密码 < 01_create.sql
-- 说明:   按外键依赖顺序建表；DROP DATABASE IF EXISTS 可重复执行
-- =====================================================================

DROP DATABASE IF EXISTS gsw_db;
CREATE DATABASE gsw_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE gsw_db;

-- =====================================================================
-- (1) 字典与用户
-- =====================================================================

-- 用户（三角色同表）
CREATE TABLE sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username      VARCHAR(50)  NOT NULL                  COMMENT '登录名，4-20位字母数字下划线',
  password_hash VARCHAR(128) NOT NULL                  COMMENT 'PBKDF2 散列值（Base64）',
  salt          VARCHAR(32)  NOT NULL                  COMMENT '每用户随机盐（Base64）',
  nickname      VARCHAR(50)  DEFAULT NULL              COMMENT '昵称',
  role          VARCHAR(16)  NOT NULL DEFAULT 'STUDENT' COMMENT 'STUDENT/TEACHER/ADMIN',
  stage         VARCHAR(16)  DEFAULT NULL              COMMENT '学段：小学/初中/高中/成人',
  textbook_edition VARCHAR(32) DEFAULT NULL            COMMENT '教材版本（如部编版）',
  study_goal    VARCHAR(500) DEFAULT NULL              COMMENT '学习目标（敏感词过滤后入库）',
  email         VARCHAR(100) DEFAULT NULL,
  avatar_path   VARCHAR(255) DEFAULT NULL              COMMENT '头像相对路径',
  status        TINYINT      NOT NULL DEFAULT 1        COMMENT '1正常 0禁用（逻辑删除）',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_login_at DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 登录令牌（每次登录签发一枚，数据库只保存 SHA-256 摘要，支持注销与过期）
CREATE TABLE sys_user_token (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  user_id     BIGINT      NOT NULL COMMENT '所属用户',
  token_hash  CHAR(64)    NOT NULL COMMENT '令牌 SHA-256 摘要',
  expires_at  DATETIME    NOT NULL COMMENT '过期时间',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_token_hash (token_hash),
  KEY idx_user (user_id),
  KEY idx_expires (expires_at),
  CONSTRAINT fk_token_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录令牌表';

-- 朝代字典
CREATE TABLE dynasty (
  id      INT         NOT NULL AUTO_INCREMENT,
  name    VARCHAR(20) NOT NULL COMMENT '先秦/汉魏/南北朝/隋唐/宋/元/明/清',
  sort_no INT         NOT NULL DEFAULT 0,
  intro   TEXT,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='朝代字典';

-- 体裁字典
CREATE TABLE genre (
  id      INT         NOT NULL AUTO_INCREMENT,
  name    VARCHAR(20) NOT NULL COMMENT '五言绝句/七言律诗/词/曲/赋/散文/乐府',
  sort_no INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体裁字典';

-- 作者
CREATE TABLE author (
  id         INT          NOT NULL AUTO_INCREMENT,
  name       VARCHAR(50)  NOT NULL,
  dynasty_id INT          NOT NULL,
  alias      VARCHAR(50)  DEFAULT NULL COMMENT '字/号',
  birth_year SMALLINT     DEFAULT NULL COMMENT '负数表示公元前',
  death_year SMALLINT     DEFAULT NULL,
  intro      TEXT,
  avatar_path VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name_dynasty (name, dynasty_id),
  KEY idx_dynasty (dynasty_id),
  CONSTRAINT fk_author_dynasty FOREIGN KEY (dynasty_id) REFERENCES dynasty (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作者表';

-- =====================================================================
-- (2) 诗文与分句
-- =====================================================================

-- 诗文（内容轴核心）
CREATE TABLE poem (
  id               INT          NOT NULL AUTO_INCREMENT,
  title            VARCHAR(100) NOT NULL,
  author_id        INT          NOT NULL,
  dynasty_id       INT          NOT NULL,
  genre_id         INT          DEFAULT NULL,
  content          TEXT         NOT NULL COMMENT '整篇原文，段落以\n分隔',
  translation      TEXT         COMMENT '整篇译文',
  appreciation     TEXT         COMMENT '赏析',
  background       TEXT         COMMENT '创作背景',
  famous_line      VARCHAR(200) COMMENT '名句，参与检索与卡片展示',
  audio_path        VARCHAR(255) COMMENT '整篇朗读音频',
  grade_stage      VARCHAR(16)  COMMENT '小学/初中/高中/成人',
  textbook_edition VARCHAR(20)  COMMENT '部编版/人教版',
  textbook_volume  VARCHAR(20)  COMMENT '如：八年级上',
  unit_no          INT          COMMENT '单元序号',
  order_no         INT          COMMENT '单元内顺序（教材排序用）',
  difficulty       VARCHAR(16)  COMMENT '入门/基础/进阶/拓展',
  view_count       INT          NOT NULL DEFAULT 0,
  status           TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0下架',
  search_text      VARCHAR(500) COMMENT '冗余检索列：篇名+作者+名句+首句+标签',
  created_by       BIGINT       COMMENT '录入人（管理员）',
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_author (author_id),
  KEY idx_dynasty_genre (dynasty_id, genre_id),
  KEY idx_stage_volume (grade_stage, textbook_volume, unit_no, order_no),
  KEY idx_status_view (status, view_count),
  KEY idx_status_dynasty (status, dynasty_id),
  KEY idx_status_genre (status, genre_id),
  KEY idx_status_stage (status, grade_stage),
  KEY idx_status_scope_id (status, textbook_edition, id),
  KEY idx_dynasty_status_id (dynasty_id, status, id),
  KEY idx_genre_status_id (genre_id, status, id),
  CONSTRAINT fk_poem_author  FOREIGN KEY (author_id)  REFERENCES author (id),
  CONSTRAINT fk_poem_dynasty FOREIGN KEY (dynasty_id) REFERENCES dynasty (id),
  CONSTRAINT fk_poem_genre   FOREIGN KEY (genre_id)   REFERENCES genre (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='诗文表';

-- 诗文句（逐句对照与句级朗读的载体）
CREATE TABLE poem_line (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  poem_id   INT          NOT NULL,
  line_no   INT          NOT NULL COMMENT '句序，从1开始',
  line_text VARCHAR(200) NOT NULL COMMENT '原句',
  note      VARCHAR(500) COMMENT '本句字词注释',
  trans     VARCHAR(500) COMMENT '本句译句',
  pinyin    VARCHAR(200) COMMENT '生僻字拼音标注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_poem_line (poem_id, line_no),
  CONSTRAINT fk_line_poem FOREIGN KEY (poem_id) REFERENCES poem (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='诗文分句表';

-- 标签
CREATE TABLE tag (
  id        INT         NOT NULL AUTO_INCREMENT,
  name      VARCHAR(30) NOT NULL,
  category  VARCHAR(16) NOT NULL COMMENT 'THEME主题/EXAM考点/COURSE课程类型',
  use_count INT         NOT NULL DEFAULT 0 COMMENT '冗余使用次数，用于排序与合并判断',
  status    TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0停用（合并后停用旧标签）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_name_cat (name, category),
  KEY idx_cat_status (category, status, use_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签字典';

-- 诗文—标签 中间表
CREATE TABLE poem_tag (
  poem_id INT NOT NULL,
  tag_id  INT NOT NULL,
  PRIMARY KEY (poem_id, tag_id),
  KEY idx_tag (tag_id),
  CONSTRAINT fk_pt_poem FOREIGN KEY (poem_id) REFERENCES poem (id) ON DELETE CASCADE,
  CONSTRAINT fk_pt_tag  FOREIGN KEY (tag_id)  REFERENCES tag (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='诗文标签关联';

-- =====================================================================
-- (3) 课程与关联
-- =====================================================================

CREATE TABLE course (
  id               INT          NOT NULL AUTO_INCREMENT,
  title            VARCHAR(120) NOT NULL,
  type             VARCHAR(10)  NOT NULL COMMENT 'VIDEO视频/AUDIO音频/TEXT图文',
  teacher_id       BIGINT       NOT NULL,
  grade_stage      VARCHAR(16),
  textbook_edition VARCHAR(20),
  difficulty       VARCHAR(16),
  summary          VARCHAR(500) COMMENT '一句话简介，列表页展示',
  cover_path       VARCHAR(255),
  video_path       VARCHAR(255),
  audio_path       VARCHAR(255),
  handout          MEDIUMTEXT   COMMENT '讲义正文，纯文本按空行分段',
  duration_sec     INT          NOT NULL DEFAULT 0 COMMENT '时长（秒）',
  view_count       INT          NOT NULL DEFAULT 0,
  status           VARCHAR(12)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
  audit_status     VARCHAR(12)  NOT NULL DEFAULT 'PENDING' COMMENT '审核状态 PENDING/APPROVED/REJECTED',
  audit_remark     VARCHAR(255) DEFAULT NULL COMMENT '审核意见（驳回原因等）',
  audited_by       BIGINT       DEFAULT NULL COMMENT '审核管理员用户ID',
  audited_at       DATETIME     DEFAULT NULL COMMENT '最近审核时间',
  sort_no          INT          NOT NULL DEFAULT 0,
  search_text      VARCHAR(500) COMMENT '冗余检索列：标题+简介+关联诗文名+教师名',
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_teacher_status (teacher_id, status),
  KEY idx_stage_status (grade_stage, status, sort_no),
  KEY idx_type_status (type, status),
  KEY idx_status_audit (status, audit_status),
  CONSTRAINT fk_course_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

CREATE TABLE course_poem (
  course_id  INT     NOT NULL,
  poem_id    INT     NOT NULL,
  is_primary TINYINT NOT NULL DEFAULT 0 COMMENT '1=主讲解篇目',
  PRIMARY KEY (course_id, poem_id),
  KEY idx_poem (poem_id),
  CONSTRAINT fk_cp_course FOREIGN KEY (course_id) REFERENCES course (id) ON DELETE CASCADE,
  CONSTRAINT fk_cp_poem   FOREIGN KEY (poem_id)   REFERENCES poem (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程诗文关联';

CREATE TABLE course_tag (
  course_id INT NOT NULL,
  tag_id    INT NOT NULL,
  PRIMARY KEY (course_id, tag_id),
  KEY idx_tag (tag_id),
  CONSTRAINT fk_ct_course FOREIGN KEY (course_id) REFERENCES course (id) ON DELETE CASCADE,
  CONSTRAINT fk_ct_tag    FOREIGN KEY (tag_id)    REFERENCES tag (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程标签关联';

-- =====================================================================
-- (4) 题库与作答
-- =====================================================================

CREATE TABLE question (
  id          INT          NOT NULL AUTO_INCREMENT,
  poem_id     INT          DEFAULT NULL,
  course_id   INT          DEFAULT NULL,
  type        VARCHAR(10)  NOT NULL COMMENT 'SINGLE单选/BLANK填空/ESSAY简答',
  stem        VARCHAR(500) NOT NULL COMMENT '题干',
  answer      VARCHAR(500) NOT NULL COMMENT '标准答案；单选存选项标号',
  analysis    TEXT         COMMENT '解析',
  exam_tag_id INT         DEFAULT NULL COMMENT '考点标签',
  difficulty  VARCHAR(16),
  sort_no     INT          NOT NULL DEFAULT 0,
  status      TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  KEY idx_poem (poem_id, status, sort_no),
  KEY idx_course (course_id),
  CONSTRAINT fk_q_poem   FOREIGN KEY (poem_id)   REFERENCES poem (id) ON DELETE CASCADE,
  CONSTRAINT fk_q_course FOREIGN KEY (course_id) REFERENCES course (id) ON DELETE CASCADE,
  CONSTRAINT fk_q_tag    FOREIGN KEY (exam_tag_id) REFERENCES tag (id),
  CONSTRAINT ck_q_owner CHECK (poem_id IS NOT NULL OR course_id IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目表';

CREATE TABLE question_option (
  id          INT          NOT NULL AUTO_INCREMENT,
  question_id INT          NOT NULL,
  label       CHAR(1)      NOT NULL COMMENT 'A/B/C/D',
  content     VARCHAR(300) NOT NULL,
  is_correct  TINYINT      NOT NULL DEFAULT 0,
  sort_no     INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_q_label (question_id, label),
  CONSTRAINT fk_opt_q FOREIGN KEY (question_id) REFERENCES question (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目选项';

-- 学习记录：用户 ↔ 诗文/课程 多对多，关系带状态
CREATE TABLE learning_record (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  user_id         BIGINT       NOT NULL,
  target_type     VARCHAR(10)  NOT NULL COMMENT 'POEM/COURSE',
  target_id       INT          NOT NULL,
  progress        DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '百分比 0-100',
  last_position   INT          NOT NULL DEFAULT 0 COMMENT '诗文=句序，课程=秒',
  learned_seconds INT          NOT NULL DEFAULT 0,
  finished        TINYINT      NOT NULL DEFAULT 0,
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_target (user_id, target_type, target_id),
  KEY idx_user_time (user_id, updated_at),
  CONSTRAINT fk_lr_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习记录';

-- 答题记录：用户 ↔ 题目 多对多，错题本由此派生
CREATE TABLE answer_record (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  user_id      BIGINT       NOT NULL,
  question_id  INT          NOT NULL,
  paper_no     VARCHAR(40)  NOT NULL COMMENT '一次交卷的批次号（绑定一次性 formToken）',
  user_answer  VARCHAR(500) COMMENT '用户答案；简答存原文',
  is_correct   TINYINT      NOT NULL DEFAULT 0 COMMENT '1正确 0错误 -1待批阅(简答题)',
  cost_seconds INT          NOT NULL DEFAULT 0,
  essay_score  INT          DEFAULT NULL COMMENT '简答题教师批阅得分 0-20，NULL 为待批阅',
  teacher_comment VARCHAR(500) DEFAULT NULL COMMENT '教师评语（已做敏感词清洗）',
  graded_by    BIGINT       DEFAULT NULL COMMENT '批阅教师用户 ID',
  graded_at    DATETIME     DEFAULT NULL COMMENT '批阅时间',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_correct (user_id, is_correct, created_at),
  KEY idx_question (question_id),
  UNIQUE KEY uk_paper_question (paper_no, question_id),
  CONSTRAINT fk_ar_user FOREIGN KEY (user_id)     REFERENCES sys_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_ar_q    FOREIGN KEY (question_id) REFERENCES question (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答题记录';

-- =====================================================================
-- (5) 用户产出与辅助表
-- =====================================================================

CREATE TABLE note (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  user_id      BIGINT        NOT NULL,
  poem_id      INT           DEFAULT NULL,
  course_id    INT           DEFAULT NULL,
  quote        VARCHAR(200)  COMMENT '引用原句',
  content      VARCHAR(2000) NOT NULL,
  is_public    TINYINT       NOT NULL DEFAULT 0 COMMENT '1公开（进审核）',
  audit_status VARCHAR(10)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user (user_id, updated_at),
  KEY idx_poem (poem_id),
  KEY idx_audit (is_public, audit_status),
  CONSTRAINT fk_note_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_note_poem FOREIGN KEY (poem_id) REFERENCES poem (id) ON DELETE CASCADE,
  CONSTRAINT ck_note_owner CHECK (poem_id IS NOT NULL OR course_id IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习笔记';

CREATE TABLE favorite (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  user_id     BIGINT      NOT NULL,
  target_type VARCHAR(10) NOT NULL COMMENT 'POEM/COURSE/QUESTION',
  target_id   INT         NOT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_target (user_id, target_type, target_id),
  CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏（多态关联）';

CREATE TABLE comment (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  user_id      BIGINT        NOT NULL,
  course_id    INT           NOT NULL,
  parent_id    BIGINT        DEFAULT NULL COMMENT '父评论，NULL为楼层',
  content      VARCHAR(1000) NOT NULL,
  audit_status VARCHAR(10)   NOT NULL DEFAULT 'PENDING',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_course_status (course_id, audit_status, created_at),
  KEY idx_parent (parent_id),
  CONSTRAINT fk_cm_user   FOREIGN KEY (user_id)   REFERENCES sys_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_cm_course FOREIGN KEY (course_id) REFERENCES course (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程讨论';

CREATE TABLE attachment (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  owner_id      BIGINT       NOT NULL,
  biz_type      VARCHAR(16)  NOT NULL COMMENT 'AVATAR/COVER/VIDEO/AUDIO/IMAGE',
  biz_id        BIGINT       DEFAULT NULL,
  path          VARCHAR(255) NOT NULL COMMENT '相对 uploads 的路径',
  original_name VARCHAR(200),
  size_bytes    BIGINT       NOT NULL DEFAULT 0,
  mime          VARCHAR(100),
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_owner (owner_id, biz_type),
  CONSTRAINT fk_att_user FOREIGN KEY (owner_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体附件';

CREATE TABLE sensitive_word (
  id         INT         NOT NULL AUTO_INCREMENT,
  word       VARCHAR(50) NOT NULL,
  level      TINYINT     NOT NULL DEFAULT 1 COMMENT '1替换 2拦截',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_word (word)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词库';

CREATE TABLE search_log (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      DEFAULT NULL COMMENT '匿名搜索为 NULL',
  keyword    VARCHAR(50) NOT NULL,
  hit_count  INT         NOT NULL DEFAULT 0,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_keyword (keyword),
  KEY idx_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='搜索词统计';

CREATE TABLE operation_log (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      DEFAULT NULL,
  action     VARCHAR(50) NOT NULL COMMENT '如：POEM_UPDATE / COURSE_PUBLISH / USER_DISABLE',
  target     VARCHAR(100) COMMENT '目标描述',
  ip         VARCHAR(45),
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_time (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作留痕';

-- =====================================================================
-- 学习体验扩展表：背诵目标计划 + 每日学习活跃记录（与 05 升级脚本一致）
-- =====================================================================
CREATE TABLE IF NOT EXISTS study_plan (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT NOT NULL,
  poem_id     INT NOT NULL,
  target_date DATE NOT NULL,
  status      VARCHAR(16) NOT NULL DEFAULT 'DOING',
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME DEFAULT NULL,
  KEY idx_user_status_date (user_id, status, target_date),
  KEY idx_poem (poem_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='背诵目标计划';

CREATE TABLE IF NOT EXISTS learning_daily (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id         BIGINT NOT NULL,
  stat_date       DATE NOT NULL,
  learned_seconds INT NOT NULL DEFAULT 0,
  touch_count     INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_user_date (user_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日学习活跃记录';

-- =====================================================================
-- 完成自检
-- =====================================================================
SELECT '=== 建表完成 ===' AS msg;
SELECT COUNT(*) AS table_count FROM information_schema.tables WHERE table_schema = 'gsw_db';
