package com.gsw.dao.impl;

import com.gsw.bean.Tag;
import com.gsw.dao.TagDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TagDaoImpl implements TagDao {

    private Tag map(ResultSet rs) throws SQLException {
        Tag t = new Tag();
        t.setId(rs.getInt("id"));
        t.setName(rs.getString("name"));
        t.setCategory(rs.getString("category"));
        t.setUseCount(rs.getInt("use_count"));
        t.setStatus(rs.getInt("status"));
        return t;
    }

    @Override
    public List<Tag> findAll(String category, int limit, int offset) {
        StringBuilder sql = new StringBuilder("SELECT * FROM tag WHERE 1=1 ");
        if (category != null && !category.isEmpty()) sql.append(" AND category = ? ");
        sql.append(" ORDER BY status DESC, use_count DESC, id ASC LIMIT ? OFFSET ?");
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Tag> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            int i = 1;
            if (category != null && !category.isEmpty()) ps.setString(i++, category);
            ps.setInt(i++, limit);
            ps.setInt(i, offset);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询标签失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long count(String category) {
        String sql = "SELECT COUNT(*) FROM tag WHERE 1=1 " + (category != null && !category.isEmpty() ? " AND category = ? " : "");
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (category != null && !category.isEmpty()) ps.setString(1, category);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计标签失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<Tag> findEnabled() {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Tag> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT * FROM tag WHERE status = 1 ORDER BY category ASC, use_count DESC, id ASC");
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询启用标签失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Tag findById(int id) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT * FROM tag WHERE id = ?");
            ps.setInt(1, id);
            rs = ps.executeQuery();
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询标签失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void insert(String name, String category) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("INSERT INTO tag (name, category, use_count, status) VALUES (?, ?, 0, 1)");
            ps.setString(1, name);
            ps.setString(2, category);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalArgumentException("新增标签失败（同分类下可能已存在）：" + name);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void merge(int sourceId, int targetId) {
        if (sourceId == targetId) throw new IllegalArgumentException("不能将标签合并到自身");
        Connection conn = null;
        try {
            conn = DbUtil.getConnection();
            conn.setAutoCommit(false);
            Tag source = findByIdInTx(conn, sourceId);
            Tag target = findByIdInTx(conn, targetId);
            if (source == null || target == null) throw new IllegalArgumentException("源标签或目标标签不存在");
            if (!source.getCategory().equals(target.getCategory())) {
                throw new IllegalArgumentException("不同分类的标签不能合并");
            }
            try (PreparedStatement p1 = conn.prepareStatement(
                    "INSERT IGNORE INTO poem_tag (poem_id, tag_id) SELECT poem_id, ? FROM poem_tag WHERE tag_id = ?")) {
                p1.setInt(1, targetId);
                p1.setInt(2, sourceId);
                p1.executeUpdate();
            }
            try (PreparedStatement p2 = conn.prepareStatement("DELETE FROM poem_tag WHERE tag_id = ?")) {
                p2.setInt(1, sourceId);
                p2.executeUpdate();
            }
            try (PreparedStatement p3 = conn.prepareStatement(
                    "INSERT IGNORE INTO course_tag (course_id, tag_id) SELECT course_id, ? FROM course_tag WHERE tag_id = ?")) {
                p3.setInt(1, targetId);
                p3.setInt(2, sourceId);
                p3.executeUpdate();
            }
            try (PreparedStatement p4 = conn.prepareStatement("DELETE FROM course_tag WHERE tag_id = ?")) {
                p4.setInt(1, sourceId);
                p4.executeUpdate();
            }
            try (PreparedStatement p5 = conn.prepareStatement("UPDATE tag SET status = 0 WHERE id = ?")) {
                p5.setInt(1, sourceId);
                p5.executeUpdate();
            }
            refreshUseCounts(conn);
            conn.commit();
        } catch (SQLException e) {
            if (conn != null) { try { conn.rollback(); } catch (SQLException ignored) {} }
            throw new RuntimeException("合并标签失败", e);
        } catch (IllegalArgumentException e) {
            if (conn != null) { try { conn.rollback(); } catch (SQLException ignored) {} }
            throw e;
        } finally {
            DbUtil.close(conn, null);
        }
    }

    @Override
    public void updateStatus(int id, int status) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("UPDATE tag SET status = ? WHERE id = ?");
            ps.setInt(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新标签状态失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void refreshUseCounts() {
        Connection conn = null;
        try {
            conn = DbUtil.getConnection();
            refreshUseCounts(conn);
        } catch (SQLException e) {
            throw new RuntimeException("刷新标签使用次数失败", e);
        } finally {
            DbUtil.close(conn, null);
        }
    }

    private void refreshUseCounts(Connection conn) throws SQLException {
        String sql = "UPDATE tag SET use_count = "
                + "(SELECT COUNT(*) FROM poem_tag pt WHERE pt.tag_id = tag.id) + "
                + "(SELECT COUNT(*) FROM course_tag ct WHERE ct.tag_id = tag.id)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private Tag findByIdInTx(Connection conn, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM tag WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }
}
