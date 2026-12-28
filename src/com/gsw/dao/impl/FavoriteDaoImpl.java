package com.gsw.dao.impl;

import com.gsw.bean.Favorite;
import com.gsw.dao.FavoriteDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class FavoriteDaoImpl implements FavoriteDao {

    @Override
    public boolean exists(long userId, String targetType, int targetId) {
        String sql = "SELECT 1 FROM favorite WHERE user_id = ? AND target_type = ? AND target_id = ? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, targetType);
            ps.setInt(3, targetId);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            throw new RuntimeException("查询收藏失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void insert(long userId, String targetType, int targetId) {
        String sql = "INSERT IGNORE INTO favorite (user_id, target_type, target_id) VALUES (?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, targetType);
            ps.setInt(3, targetId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("新增收藏失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void delete(long userId, String targetType, int targetId) {
        String sql = "DELETE FROM favorite WHERE user_id = ? AND target_type = ? AND target_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, targetType);
            ps.setInt(3, targetId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("取消收藏失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public List<Favorite> findByUser(long userId) {
        String sql = "SELECT f.*, "
                + "CASE f.target_type WHEN 'POEM' THEN p.title WHEN 'COURSE' THEN c.title ELSE '学习内容' END AS title, "
                + "CASE f.target_type "
                + " WHEN 'POEM' THEN CONCAT(COALESCE(d.name,''),' · ',COALESCE(p.grade_stage,''),' · ',COALESCE(p.famous_line,'')) "
                + " WHEN 'COURSE' THEN CONCAT(COALESCE(u.nickname,''),' · ',COALESCE(c.grade_stage,''),' · ',COALESCE(c.type,'')) "
                + " ELSE '' END AS meta "
                + "FROM favorite f "
                + "LEFT JOIN poem p ON f.target_type = 'POEM' AND f.target_id = p.id "
                + "LEFT JOIN dynasty d ON p.dynasty_id = d.id "
                + "LEFT JOIN course c ON f.target_type = 'COURSE' AND f.target_id = c.id "
                + "LEFT JOIN sys_user u ON c.teacher_id = u.id "
                + "WHERE f.user_id = ? ORDER BY f.created_at DESC, f.id DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Favorite> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                Favorite f = new Favorite();
                f.setId(rs.getLong("id"));
                f.setUserId(rs.getLong("user_id"));
                f.setTargetType(rs.getString("target_type"));
                f.setTargetId(rs.getInt("target_id"));
                f.setTitle(rs.getString("title"));
                f.setMeta(rs.getString("meta"));
                f.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(f);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询收藏列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int countByUser(long userId) {
        String sql = "SELECT COUNT(*) FROM favorite WHERE user_id = ?";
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
            throw new RuntimeException("统计收藏失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
