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
}
