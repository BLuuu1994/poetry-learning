package com.gsw.dao.impl;

import com.gsw.bean.CourseComment;
import com.gsw.dao.CommentDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class CommentDaoImpl implements CommentDao {

    private static final String SELECT_BASE =
            "SELECT cm.*, COALESCE(NULLIF(u.nickname,''), u.username) AS user_name, u.role AS user_role, c.title AS course_title "
          + "FROM comment cm JOIN sys_user u ON cm.user_id = u.id LEFT JOIN course c ON cm.course_id = c.id ";

    private CourseComment map(ResultSet rs) throws SQLException {
        CourseComment cm = new CourseComment();
        cm.setId(rs.getLong("id"));
        cm.setUserId(rs.getLong("user_id"));
        cm.setUserName(rs.getString("user_name"));
        cm.setUserRole(rs.getString("user_role"));
        cm.setCourseId(rs.getInt("course_id"));
        cm.setCourseTitle(rs.getString("course_title"));
        long parentId = rs.getLong("parent_id");
        cm.setParentId(rs.wasNull() ? null : parentId);
        cm.setContent(rs.getString("content"));
        cm.setAuditStatus(rs.getString("audit_status"));
        cm.setCreatedAt(rs.getTimestamp("created_at"));
        return cm;
    }

    @Override
    public long insert(long userId, int courseId, Long parentId, String content) {
        String sql = "INSERT INTO comment (user_id, course_id, parent_id, content, audit_status) VALUES (?,?,?,?,'PENDING')";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setInt(2, courseId);
            if (parentId == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, parentId);
            ps.setString(4, content);
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("发表课程评论失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<CourseComment> findApprovedByCourse(int courseId, int limit) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<CourseComment> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(SELECT_BASE + " WHERE cm.course_id = ? AND cm.audit_status = 'APPROVED' ORDER BY cm.id DESC LIMIT ?");
            ps.setInt(1, courseId);
            ps.setInt(2, limit);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询课程评论失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private String adminWhere(String auditStatus, String keyword, List<Object> params) {
        StringBuilder w = new StringBuilder(" WHERE 1=1 ");
        if (auditStatus != null && !auditStatus.isEmpty()) {
            w.append(" AND cm.audit_status = ? ");
            params.add(auditStatus);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            w.append(" AND (cm.content LIKE ? OR c.title LIKE ? OR u.username LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return w.toString();
    }

    @Override
    public List<CourseComment> findForAdmin(String auditStatus, String keyword, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        String where = adminWhere(auditStatus, keyword, params);
        params.add(limit);
        params.add(offset);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<CourseComment> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(SELECT_BASE + where + " ORDER BY CASE WHEN cm.audit_status = 'PENDING' THEN 0 ELSE 1 END, cm.id DESC LIMIT ? OFFSET ?");
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询评论列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long countForAdmin(String auditStatus, String keyword) {
        List<Object> params = new ArrayList<>();
        String where = adminWhere(auditStatus, keyword, params);
        return count("SELECT COUNT(*) FROM comment cm JOIN sys_user u ON cm.user_id = u.id LEFT JOIN course c ON cm.course_id = c.id " + where, params.toArray());
    }

    @Override
    public long countByAudit(String auditStatus) {
        return count("SELECT COUNT(*) FROM comment WHERE audit_status = ?", auditStatus);
    }

    @Override
    public void updateAudit(long id, String auditStatus) {
        exec("UPDATE comment SET audit_status = ? WHERE id = ?", auditStatus, id);
    }

    @Override
    public void delete(long id) {
        exec("DELETE FROM comment WHERE id = ? OR parent_id = ?", id, id);
    }

    private long count(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计评论失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private void exec(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新评论失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
