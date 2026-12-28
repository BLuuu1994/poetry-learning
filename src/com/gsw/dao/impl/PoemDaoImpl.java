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
