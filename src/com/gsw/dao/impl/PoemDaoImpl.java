package com.gsw.dao.impl;

import com.gsw.bean.Poem;
import com.gsw.bean.PoemLine;
import com.gsw.dao.PoemDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PoemDaoImpl implements PoemDao {

    private static final String SELECT_COLS =
            "SELECT p.id, p.title, p.author_id, a.name AS author_name, a.intro AS author_intro, p.dynasty_id, d.name AS dynasty_name, "
          + "p.genre_id, g.name AS genre_name, p.content, p.translation, p.appreciation, p.background, "
          + "p.famous_line, p.grade_stage, p.textbook_edition, p.textbook_volume, p.unit_no, p.order_no, "
          + "p.difficulty, p.view_count, p.status, p.search_text ";

    private static final String BASE_SELECT =
            SELECT_COLS
          + "FROM poem p "
          + "JOIN author a ON p.author_id = a.id "
          + "JOIN dynasty d ON p.dynasty_id = d.id "
          + "LEFT JOIN genre g ON p.genre_id = g.id ";

    private Poem map(ResultSet rs) throws SQLException {
        Poem p = new Poem();
        p.setId(rs.getInt("id"));
        p.setTitle(rs.getString("title"));
        p.setAuthorId(rs.getInt("author_id"));
        p.setAuthorName(rs.getString("author_name"));
        p.setAuthorIntro(rs.getString("author_intro"));
        p.setDynastyId(rs.getInt("dynasty_id"));
        p.setDynastyName(rs.getString("dynasty_name"));
        int genreId = rs.getInt("genre_id");
        p.setGenreId(rs.wasNull() ? null : genreId);
        p.setGenreName(rs.getString("genre_name"));
        p.setContent(rs.getString("content"));
        p.setTranslation(rs.getString("translation"));
        p.setAppreciation(rs.getString("appreciation"));
        p.setBackground(rs.getString("background"));
        p.setFamousLine(rs.getString("famous_line"));
        p.setGradeStage(rs.getString("grade_stage"));
        p.setTextbookEdition(rs.getString("textbook_edition"));
        p.setTextbookVolume(rs.getString("textbook_volume"));
        int unitNo = rs.getInt("unit_no");
        p.setUnitNo(rs.wasNull() ? null : unitNo);
        int orderNo = rs.getInt("order_no");
        p.setOrderNo(rs.wasNull() ? null : orderNo);
        p.setDifficulty(rs.getString("difficulty"));
        p.setViewCount(rs.getInt("view_count"));
        p.setStatus(rs.getInt("status"));
        p.setSearchText(rs.getString("search_text"));
        return p;
    }

    /** LIKE 通配符转义（配合 ESCAPE '!'），防止 %、_ 被当作任意匹配 */
    static String escapeLike(String kw) {
        return kw.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private String searchFilterSql(String dynasty, String genre, String stage, List<Object> params) {
        StringBuilder sb = new StringBuilder();
        if (dynasty != null && !dynasty.isEmpty()) {
            sb.append(" AND p.dynasty_id = (SELECT id FROM dynasty WHERE name = ?) ");
            params.add(dynasty);
        }
        if (genre != null && !genre.isEmpty()) {
            sb.append(" AND p.genre_id = (SELECT id FROM genre WHERE name = ?) ");
            params.add(genre);
        }
        if (stage != null && !stage.isEmpty()) {
            sb.append(" AND p.grade_stage = ? ");
            params.add(stage);
        }
        return sb.toString();
    }

    private List<Poem> queryList(String sql, List<Object> params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Poem> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询诗文失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    // 全文索引（ngram）可用性缓存：避免每次查询都查 information_schema
    private static volatile boolean ftChecked = false;
    private static volatile boolean ftAvailable = false;
    private static volatile long ftCheckedAt = 0L;

    /** 是否已建 ft_poem_search ngram 全文索引（5 分钟缓存一次检测结果） */
    public static boolean isFullTextReady() {
        long now = System.currentTimeMillis();
        if (ftChecked && now - ftCheckedAt < 5 * 60_000L) return ftAvailable;
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        boolean ok = false;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT COUNT(*) FROM information_schema.STATISTICS "
                    + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'poem' AND INDEX_NAME = 'ft_poem_search' AND INDEX_TYPE = 'FULLTEXT'");
            rs = ps.executeQuery();
            ok = rs.next() && rs.getInt(1) > 0;
        } catch (SQLException ignored) {
            ok = false;
        } finally {
            DbUtil.close(conn, ps, rs);
        }
        ftAvailable = ok;
        ftChecked = true;
        ftCheckedAt = now;
        return ok;
    }

    private static boolean useFullText(String kw) {
        // 中文 1 个字小于 ngram_token_size=2，走篇名/名句/作者检索；全文索引未安装时也走该快速路径
        return kw != null && kw.trim().length() >= 2 && isFullTextReady();
    }

    /**
     * 将用户输入转为 BOOLEAN MODE 短语查询：
     * 清洗布尔运算符特殊字符，按空白分词并以 +"短语1" +"短语2" 形式要求所有短语必须连续命中。
     * 避免自然语言模式把「不存在的词xyz987654」拆成零散二元词（如「的词」）导致假阳性几十条结果。
     */
    public static String toBooleanQuery(String kw) {
        String clean = kw.replace("\"", " ").replaceAll("[()+<>~*@\\\\\\[\\]]", " ").trim();
        String[] parts = clean.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append("+\"").append(p).append("\"");
        }
        return sb.toString();
    }

    @Override
    public List<Poem> searchRelevant(String keyword, String dynasty, String genre, String stage, int limit, int offset) {
        String kw = keyword.trim();
        String like = "%" + escapeLike(kw) + "%";
        String prefix = escapeLike(kw) + "%";
        boolean ft = useFullText(kw);
        List<Object> filterParams = new ArrayList<>();
        String filterSql = searchFilterSql(dynasty, genre, stage, filterParams);

        String caseSql = "CASE WHEN p.title = ? THEN 1000 WHEN p.title LIKE ? ESCAPE '!' THEN 600 "
                + "WHEN p.famous_line LIKE ? ESCAPE '!' THEN 300 WHEN a.name LIKE ? ESCAPE '!' THEN 150 ELSE 0 END";
        List<Object> ordered = new ArrayList<>();
        String where;
        if (ft) {
            String bq = toBooleanQuery(kw);
            String scoreSql = "(" + caseSql + " + MATCH(p.search_text) AGAINST (? IN BOOLEAN MODE) * 10)";
            // search_text 已含「篇名 作者 正文 关键词」，WHERE 纯走 MATCH 才能命中 fulltext 索引（避免 OR LIKE 触发全表扫描）
            // 占位顺序：CASE 4 个 → 权重 MATCH 1 个 → WHERE MATCH 1 个 → 筛选 → 分页
            ordered.add(kw); ordered.add(prefix); ordered.add(like); ordered.add(like);
            ordered.add(bq);
            ordered.add(bq);
            where = "p.status = 1 AND MATCH(p.search_text) AGAINST (? IN BOOLEAN MODE) ";
            String inner = "SELECT p.id, " + scoreSql + " AS rel_score "
                    + "FROM poem p JOIN author a ON p.author_id = a.id WHERE " + where + filterSql
                    + "ORDER BY rel_score DESC, p.view_count DESC, p.id ASC LIMIT ? OFFSET ? ";
            ordered.addAll(filterParams);
            ordered.add(limit);
            ordered.add(offset);
            String sql = SELECT_COLS
                    + "FROM (" + inner + ") t JOIN poem p ON p.id = t.id "
                    + "JOIN author a ON p.author_id = a.id JOIN dynasty d ON p.dynasty_id = d.id "
                    + "LEFT JOIN genre g ON p.genre_id = g.id ORDER BY t.rel_score DESC, p.view_count DESC, p.id ASC";
            return queryList(sql, ordered);
        } else {
            // 无全文索引或单字关键词：仅在篇名/名句/作者上做行内 LIKE（绝不全表扫 search_text LOB，保证 <1s）
            ordered.add(kw); ordered.add(prefix); ordered.add(like); ordered.add(like);
            ordered.add(like); ordered.add(like); ordered.add(like);
            where = "p.status = 1 AND (p.title LIKE ? ESCAPE '!' OR p.famous_line LIKE ? ESCAPE '!' OR a.name LIKE ? ESCAPE '!') ";
            ordered.addAll(filterParams);
            ordered.add(limit);
            ordered.add(offset);
            String inner = "SELECT p.id, " + caseSql + " AS rel_score "
                    + "FROM poem p JOIN author a ON p.author_id = a.id WHERE " + where + filterSql
                    + "ORDER BY rel_score DESC, p.view_count DESC, p.id ASC LIMIT ? OFFSET ? ";
            String sql = SELECT_COLS
                    + "FROM (" + inner + ") t JOIN poem p ON p.id = t.id "
                    + "JOIN author a ON p.author_id = a.id JOIN dynasty d ON p.dynasty_id = d.id "
                    + "LEFT JOIN genre g ON p.genre_id = g.id ORDER BY t.rel_score DESC, p.view_count DESC, p.id ASC";
            return queryList(sql, ordered);
        }
    }

    @Override
    public long countSearchRelevant(String keyword, String dynasty, String genre, String stage) {
        String kw = keyword.trim();
        List<Object> params = new ArrayList<>();
        String filterSql = searchFilterSql(dynasty, genre, stage, params);
        String where;
        if (useFullText(kw)) {
            params = new ArrayList<>();
            where = "p.status = 1 AND MATCH(p.search_text) AGAINST (? IN BOOLEAN MODE) ";
            params.add(toBooleanQuery(kw));
            List<Object> fp = new ArrayList<>();
            filterSql = searchFilterSql(dynasty, genre, stage, fp);
            params.addAll(fp);
        } else {
            params.add("%" + escapeLike(kw) + "%");
            params.add("%" + escapeLike(kw) + "%");
            params.add("%" + escapeLike(kw) + "%");
            where = "p.status = 1 AND (p.title LIKE ? ESCAPE '!' OR p.famous_line LIKE ? ESCAPE '!' OR a.name LIKE ? ESCAPE '!') ";
            List<Object> fp = new ArrayList<>();
            filterSql = searchFilterSql(dynasty, genre, stage, fp);
            params.addAll(fp);
        }
        String sql = "SELECT COUNT(*) FROM poem p JOIN author a ON p.author_id = a.id WHERE " + where + filterSql;
        return queryCount(sql, params);
    }

    private long queryCount(String sql, List<Object> params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new RuntimeException("统计诗文数量失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    /** 轻量列映射（联想下拉只需要标题/作者/名句等元数据，避免对大文本字段做无谓读取） */
    private static final String LIGHT_COLS =
            "SELECT p.id, p.title, p.author_id, a.name AS author_name, p.dynasty_id, d.name AS dynasty_name, "
          + "p.genre_id, g.name AS genre_name, p.famous_line, p.grade_stage, p.textbook_edition, p.textbook_volume, "
          + "p.unit_no, p.order_no, p.difficulty, p.view_count, p.status, "
          + "NULL AS author_intro, NULL AS content, NULL AS translation, NULL AS appreciation, NULL AS background, NULL AS search_text "
          + "FROM poem p JOIN author a ON p.author_id = a.id JOIN dynasty d ON p.dynasty_id = d.id "
          + "LEFT JOIN genre g ON p.genre_id = g.id ";

    @Override
    public List<Poem> searchSuggest(String keyword, int limit) {
        String kw = keyword.trim();
        String prefix = escapeLike(kw) + "%";
        List<Object> params = new ArrayList<>();
        String inner;
        if (useFullText(kw)) {
            // 走 ngram 全文索引先取候选 id（不再对 37 万行做 %kw% 三列 OR 全表扫描），标题前缀优先
            inner = "SELECT p.id FROM poem p WHERE p.status = 1 "
                    + "AND MATCH(p.search_text) AGAINST (? IN BOOLEAN MODE) "
                    + "ORDER BY (CASE WHEN p.title LIKE ? ESCAPE '!' THEN 0 ELSE 1 END), p.view_count DESC, p.id ASC LIMIT ?";
            params.add(toBooleanQuery(kw)); params.add(prefix); params.add(limit);
        } else {
            // 无全文索引时只按标题前缀匹配（配合 LIMIT 提前截断，不读 LOB）
            inner = "SELECT p.id FROM poem p WHERE p.status = 1 AND p.title LIKE ? ESCAPE '!' "
                    + "ORDER BY p.view_count DESC, p.id ASC LIMIT ?";
            params.add(prefix); params.add(limit);
        }
        String sql = LIGHT_COLS.replace("FROM poem p", "FROM ( " + inner + " ) t JOIN poem p ON p.id = t.id ")
                + "ORDER BY (CASE WHEN p.title LIKE ? ESCAPE '!' THEN 0 ELSE 1 END), p.view_count DESC, p.id ASC";
        params.add(prefix);
        return queryList(sql, params);
    }

    @Override
    public List<Poem> findHot(int limit) {
        // 内层利用 (status, view_count) 索引只取 id（索引覆盖扫描不读大字段），外层按主键回表仅 6~20 行
        String inner = "SELECT p.id FROM poem p WHERE p.status = 1 ORDER BY p.view_count DESC, p.id ASC LIMIT ?";
        String sql = LIGHT_COLS.replace("FROM poem p", "FROM ( " + inner + " ) t JOIN poem p ON p.id = t.id ")
                + "ORDER BY p.view_count DESC, p.id ASC";
        List<Object> params = new ArrayList<>();
        params.add(limit);
        return queryList(sql, params);
    }

    private String scopeClause(String scope) {
        if ("required".equals(scope)) return " AND p.textbook_edition IS NOT NULL ";
        if ("extend".equals(scope)) return " AND p.textbook_edition IS NULL ";
        return "";
    }

    private String buildWhere(String scope, String dynasty, String genre, String stage, String keyword, String book, List<Object> params) {
        StringBuilder where = new StringBuilder(scopeClause(scope));
        if (book != null && !book.trim().isEmpty()) {
            where.append(" AND p.textbook_edition IS NOT NULL AND p.textbook_volume = ? ");
            params.add(book.trim());
        }
        if (dynasty != null && !dynasty.isEmpty()) {
            where.append(" AND p.dynasty_id = (SELECT id FROM dynasty WHERE name = ?) ");
            params.add(dynasty);
        }
        if (genre != null && !genre.isEmpty()) {
            where.append(" AND p.genre_id = (SELECT id FROM genre WHERE name = ?) ");
            params.add(genre);
        }
        if (stage != null && !stage.isEmpty()) {
            where.append(" AND p.grade_stage = ? ");
            params.add(stage);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (p.title LIKE ? OR p.famous_line LIKE ? OR p.search_text LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return where.toString();
    }

    @Override
    public List<Poem> find(String scope, String dynasty, String genre, String stage, String keyword, String book, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(scope, dynasty, genre, stage, keyword, book, params);
        String orderBy = "required".equals(scope)
                ? " ORDER BY FIELD(p.grade_stage, '小学', '初中', '高中'), "
                + "CASE WHEN p.grade_stage = '高中' THEN FIELD(p.textbook_volume, '必修上册', '必修下册', '选择性必修上册', '选择性必修中册', '选择性必修下册') "
                + "ELSE FIELD(SUBSTRING(p.textbook_volume, 1, 3), '一年级', '二年级', '三年级', '四年级', '五年级', '六年级', '七年级', '八年级', '九年级') END, "
                + "p.textbook_volume ASC, p.order_no ASC, p.id ASC "
                : " ORDER BY p.id ASC ";
        String inner = "SELECT p.* FROM poem p WHERE p.status = 1 " + where
                + orderBy + " LIMIT ? OFFSET ? ";
        String sql = SELECT_COLS
                + "FROM (" + inner + ") p "
                + "JOIN author a ON p.author_id = a.id "
                + "JOIN dynasty d ON p.dynasty_id = d.id "
                + "LEFT JOIN genre g ON p.genre_id = g.id "
                + orderBy;
        params.add(limit);
        params.add(offset);

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Poem> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询诗文列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int count(String scope, String dynasty, String genre, String stage, String keyword, String book) {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(scope, dynasty, genre, stage, keyword, book, params);
        String sql = "SELECT COUNT(*) FROM poem p WHERE p.status = 1 " + where;
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计诗文数量失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Poem findById(int id) {
        String sql = BASE_SELECT + " WHERE p.id = ? AND p.status = 1 ";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询诗文详情失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<PoemLine> findLines(int poemId) {
        String sql = "SELECT id, poem_id, line_no, line_text, note, trans, pinyin FROM poem_line WHERE poem_id = ? ORDER BY line_no ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<PoemLine> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, poemId);
            rs = ps.executeQuery();
            while (rs.next()) {
                PoemLine l = new PoemLine();
                l.setId(rs.getLong("id"));
                l.setPoemId(rs.getInt("poem_id"));
                l.setLineNo(rs.getInt("line_no"));
                l.setLineText(rs.getString("line_text"));
                l.setNote(rs.getString("note"));
                l.setTrans(rs.getString("trans"));
                l.setPinyin(rs.getString("pinyin"));
                list.add(l);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询诗文分句失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<String> findTags(int poemId) {
        String sql = "SELECT t.name FROM poem_tag pt JOIN tag t ON pt.tag_id = t.id WHERE pt.poem_id = ? ORDER BY t.id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<String> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, poemId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(rs.getString(1));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询诗文标签失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<Poem> findRelated(int poemId, int limit) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Poem> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            Integer dynastyId = null;
            ps = conn.prepareStatement("SELECT dynasty_id FROM poem WHERE id = ?");
            ps.setInt(1, poemId);
            rs = ps.executeQuery();
            if (rs.next()) dynastyId = rs.getInt(1);
            rs.close();
            ps.close();

            String outer = SELECT_COLS
                    + "FROM (%s) p "
                    + "JOIN author a ON p.author_id = a.id "
                    + "JOIN dynasty d ON p.dynasty_id = d.id "
                    + "LEFT JOIN genre g ON p.genre_id = g.id "
                    + "ORDER BY p.id ASC ";
            if (dynastyId != null) {
                String inner = "SELECT p.* FROM poem p WHERE p.status = 1 AND p.id <> ? AND p.dynasty_id = ? ORDER BY p.id ASC LIMIT ? ";
                ps = conn.prepareStatement(String.format(outer, inner));
                ps.setInt(1, poemId);
                ps.setInt(2, dynastyId);
                ps.setInt(3, limit);
                rs = ps.executeQuery();
                while (rs.next()) list.add(map(rs));
                rs.close();
                ps.close();
            }
            if (list.size() < limit) {
                String inner = "SELECT p.* FROM poem p WHERE p.status = 1 AND p.id <> ? ORDER BY p.id ASC LIMIT ? ";
                ps = conn.prepareStatement(String.format(outer, inner));
                ps.setInt(1, poemId);
                ps.setInt(2, limit + list.size());
                rs = ps.executeQuery();
                while (rs.next()) {
                    Poem p = map(rs);
                    boolean exists = false;
                    for (Poem x : list) {
                        if (x.getId() == p.getId()) { exists = true; break; }
                    }
                    if (!exists) list.add(p);
                    if (list.size() >= limit) break;
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询相关阅读失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<Poem> findByCourse(int courseId) {
        String sql = BASE_SELECT + " JOIN course_poem cp ON cp.poem_id = p.id WHERE cp.course_id = ? AND p.status = 1 ORDER BY cp.is_primary DESC, p.id ASC ";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Poem> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, courseId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询课程关联诗文失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void incrementView(int poemId) {
        String sql = "UPDATE poem SET view_count = view_count + 1 WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, poemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新浏览量失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    private List<String> distinct(String sql) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<String> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(rs.getString(1));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询筛选项失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<String> distinctDynasties() {
        return distinct("SELECT name FROM dynasty ORDER BY sort_no ASC");
    }

    @Override
    public List<String> distinctGenres() {
        return distinct("SELECT name FROM genre ORDER BY sort_no ASC");
    }

    @Override
    public List<String> distinctStages() {
        return distinct("SELECT DISTINCT grade_stage FROM poem WHERE status = 1 AND grade_stage IS NOT NULL AND grade_stage <> '' "
                + "ORDER BY FIELD(grade_stage, '小学', '初中', '高中')");
    }

    @Override
    public List<Map<String, String>> distinctBooks() {
        String sql = "SELECT DISTINCT grade_stage, textbook_volume FROM poem "
                + "WHERE status = 1 AND textbook_edition IS NOT NULL AND textbook_volume IS NOT NULL AND textbook_volume <> '' "
                + "ORDER BY FIELD(grade_stage, '小学', '初中', '高中'), "
                + "CASE WHEN grade_stage = '高中' THEN FIELD(textbook_volume, '必修上册', '必修下册', '选择性必修上册', '选择性必修中册', '选择性必修下册') "
                + "ELSE FIELD(SUBSTRING(textbook_volume, 1, 3), '一年级', '二年级', '三年级', '四年级', '五年级', '六年级', '七年级', '八年级', '九年级') END, "
                + "textbook_volume";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Map<String, String>> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("stage", rs.getString(1));
                item.put("volume", rs.getString(2));
                list.add(item);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询课内课本失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private String bookClause(String book) {
        return (book != null && !book.trim().isEmpty())
                ? " AND p.textbook_edition IS NOT NULL AND p.textbook_volume = ? " : "";
    }

    @Override
    public Map<String, Integer> countByDynasty(String scope, String book) {
        String sql = "SELECT d.name, COUNT(*) FROM poem p JOIN dynasty d ON p.dynasty_id = d.id WHERE p.status = 1 "
                + scopeClause(scope) + bookClause(book)
                + " GROUP BY p.dynasty_id, d.name, d.sort_no ORDER BY d.sort_no ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Map<String, Integer> map = new LinkedHashMap<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (book != null && !book.trim().isEmpty()) ps.setString(1, book.trim());
            rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getString(1), rs.getInt(2));
            return map;
        } catch (SQLException e) {
            throw new RuntimeException("统计朝代失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Map<String, Integer> countByGenre(String scope, String book) {
        String sql = "SELECT g.name, COUNT(*) FROM poem p JOIN genre g ON p.genre_id = g.id WHERE p.status = 1 "
                + scopeClause(scope) + bookClause(book)
                + " GROUP BY p.genre_id, g.name, g.sort_no ORDER BY g.sort_no ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Map<String, Integer> map = new LinkedHashMap<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (book != null && !book.trim().isEmpty()) ps.setString(1, book.trim());
            rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getString(1), rs.getInt(2));
            return map;
        } catch (SQLException e) {
            throw new RuntimeException("统计体裁失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Map<String, Integer> countByStage(String scope, String book) {
        String sql = "SELECT p.grade_stage, COUNT(*) FROM poem p WHERE p.status = 1 AND p.grade_stage IS NOT NULL AND p.grade_stage <> '' "
                + scopeClause(scope) + bookClause(book)
                + " GROUP BY p.grade_stage ORDER BY FIELD(p.grade_stage, '小学', '初中', '高中')";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Map<String, Integer> map = new LinkedHashMap<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (book != null && !book.trim().isEmpty()) ps.setString(1, book.trim());
            rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getString(1), rs.getInt(2));
            return map;
        } catch (SQLException e) {
            throw new RuntimeException("统计学段失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int countByScope(String scope) {
        String sql = "SELECT COUNT(*) FROM poem p WHERE p.status = 1" + scopeClause(scope);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计篇目失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private String adminWhere(String keyword, Integer status, List<Object> params) {
        StringBuilder w = new StringBuilder(" WHERE 1=1 ");
        if (status != null) {
            w.append(" AND p.status = ? ");
            params.add(status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            w.append(" AND (p.title LIKE ? OR p.author_id IN (SELECT id FROM author WHERE name LIKE ?)) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        return w.toString();
    }

    @Override
    public List<Poem> findForAdmin(String keyword, Integer status, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        String w = adminWhere(keyword, status, params);
        String inner = "SELECT id FROM poem p " + w + " ORDER BY p.id DESC LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        String sql = SELECT_COLS + "FROM (" + inner + ") t JOIN poem p ON p.id = t.id "
                + "JOIN author a ON p.author_id = a.id JOIN dynasty d ON p.dynasty_id = d.id LEFT JOIN genre g ON p.genre_id = g.id "
                + "ORDER BY p.id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Poem> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询后台诗文失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long countForAdmin(String keyword, Integer status) {
        List<Object> params = new ArrayList<>();
        String w = adminWhere(keyword, status, params);
        String sql = "SELECT COUNT(*) FROM poem p " + w;
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计后台诗文失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Poem findAnyById(int id) {
        String sql = BASE_SELECT + " WHERE p.id = ? ";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询诗文失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void updateAdminContent(int id, String title, String famousLine, String translation, String appreciation, String background, String searchText) {
        String sql = "UPDATE poem SET title = ?, famous_line = ?, translation = ?, appreciation = ?, background = ?, search_text = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, title);
            ps.setString(2, famousLine);
            ps.setString(3, translation);
            ps.setString(4, appreciation);
            ps.setString(5, background);
            ps.setString(6, searchText);
            ps.setInt(7, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新诗文内容失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void updateStatus(int id, int status) {
        String sql = "UPDATE poem SET status = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新诗文上下架失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public long countByStatus(int status) {
        String sql = "SELECT COUNT(*) FROM poem WHERE status = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, status);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计诗文状态失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
