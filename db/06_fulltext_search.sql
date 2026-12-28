-- =====================================================================
-- 诗文全文检索索引（ngram 中文分词）幂等脚本
-- 适用：已执行 01/02（以及 05）脚本的 gsw_db，开启「名句正文秒级搜索」
-- 执行：mysql -uroot -p gsw_db < 06_fulltext_search.sql
-- 耗时说明：在 37 万篇诗文规模下首次建索引约需 30–60 秒（一次性操作）；
--           不执行本脚本时系统也可正常运行（自动降级为篇名/名句/作者检索）。
-- =====================================================================

USE gsw_db;

SET @ft := (SELECT COUNT(*) FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'poem'
              AND INDEX_NAME = 'ft_poem_search' AND INDEX_TYPE = 'FULLTEXT');
SET @sql := IF(@ft = 0,
  'ALTER TABLE poem ADD FULLTEXT INDEX ft_poem_search (search_text) WITH PARSER ngram',
  'SELECT ''ft_poem_search already exists, skip'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
