package com.gsw.dao.impl;

import com.gsw.bean.Note;
import com.gsw.dao.NoteDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class NoteDaoImpl implements NoteDao {

    private Note map(ResultSet rs) throws SQLException {
        Note n = new Note();
        n.setId(rs.getLong("id"));
        n.setUserId(rs.getLong("user_id"));
        int poemId = rs.getInt("poem_id");
        n.setPoemId(rs.wasNull() ? null : poemId);
        n.setPoemTitle(rs.getString("poem_title"));
        try { n.setUserName(rs.getString("user_name")); } catch (SQLException ignored) {}
        n.setQuote(rs.getString("quote"));
        n.setContent(rs.getString("content"));
        n.setIsPublic(rs.getInt("is_public"));
        n.setAuditStatus(rs.getString("audit_status"));
        n.setCreatedAt(rs.getTimestamp("created_at"));
        return n;
    }

    @Override
    public List<Note> findByUser(long userId) {
        String sql = "SELECT n.*, p.title AS poem_title FROM note n LEFT JOIN poem p ON n.poem_id = p.id "
                + "WHERE n.user_id = ? ORDER BY n.created_at DESC, n.id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Note> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询笔记失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long insert(Note note) {
        String sql = "INSERT INTO note (user_id, poem_id, quote, content, is_public, audit_status) VALUES (?,?,?,?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, note.getUserId());
            if (note.getPoemId() == null) ps.setNull(2, java.sql.Types.INTEGER); else ps.setInt(2, note.getPoemId());
            ps.setString(3, note.getQuote());
            ps.setString(4, note.getContent());
            ps.setInt(5, note.getIsPublic());
            ps.setString(6, note.getAuditStatus());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getLong(1);
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("保存笔记失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int countByUser(long userId) {
        String sql = "SELECT COUNT(*) FROM note WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计笔记失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private static final String JOIN_SELECT =
            "SELECT n.*, p.title AS poem_title, COALESCE(NULLIF(u.nickname,''), u.username) AS user_name "
          + "FROM note n LEFT JOIN poem p ON n.poem_id = p.id JOIN sys_user u ON n.user_id = u.id ";

    @Override
    public List<Note> findApprovedByPoem(int poemId, int limit) {
        return queryList(JOIN_SELECT + " WHERE n.poem_id = ? AND n.is_public = 1 AND n.audit_status = 'APPROVED' ORDER BY n.id DESC LIMIT ?", poemId, limit);
    }

    @Override
    public List<Note> findForAdmin(String auditStatus, int limit, int offset) {
        if (auditStatus != null && !auditStatus.isEmpty()) {
            return queryList(JOIN_SELECT + " WHERE n.is_public = 1 AND n.audit_status = ? ORDER BY CASE WHEN n.audit_status = 'PENDING' THEN 0 ELSE 1 END, n.id DESC LIMIT ? OFFSET ?", auditStatus, limit, offset);
        }
        return queryList(JOIN_SELECT + " WHERE n.is_public = 1 ORDER BY CASE WHEN n.audit_status = 'PENDING' THEN 0 ELSE 1 END, n.id DESC LIMIT ? OFFSET ?", limit, offset);
    }

    private List<Note> queryList(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Note> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询笔记列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long countForAdmin(String auditStatus) {
        String sql = "SELECT COUNT(*) FROM note WHERE is_public = 1" + (auditStatus != null && !auditStatus.isEmpty() ? " AND audit_status = ?" : "");
        return countScalar(sql, auditStatus != null && !auditStatus.isEmpty() ? new Object[]{auditStatus} : new Object[0]);
    }

    @Override
    public long countByAudit(String auditStatus) {
        return countScalar("SELECT COUNT(*) FROM note WHERE is_public = 1 AND audit_status = ?", new Object[]{auditStatus});
    }

    private long countScalar(String sql, Object[] params) {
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
            throw new RuntimeException("统计公开笔记失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void updateAudit(long id, String auditStatus) {
        updateExec("UPDATE note SET audit_status = ? WHERE id = ?", auditStatus, id);
    }

    @Override
    public void delete(long id) {
        updateExec("DELETE FROM note WHERE id = ?", id);
    }

    private void updateExec(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新笔记审核状态失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
