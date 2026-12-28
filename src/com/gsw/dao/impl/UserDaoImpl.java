package com.gsw.dao.impl;

import com.gsw.bean.User;
import com.gsw.dao.UserDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class UserDaoImpl implements UserDao {

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setNickname(rs.getString("nickname"));
        u.setRole(rs.getString("role"));
        u.setStage(rs.getString("stage"));
        try {
            u.setTextbookEdition(rs.getString("textbook_edition"));
        } catch (SQLException ignored) {
            // 兼容尚未执行 04 迁移的环境
        }
        try {
            u.setStudyGoal(rs.getString("study_goal"));
        } catch (SQLException ignored) {
            // 同上
        }
        u.setEmail(rs.getString("email"));
        u.setAvatarPath(rs.getString("avatar_path"));
        u.setStatus(rs.getInt("status"));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        u.setLastLoginAt(rs.getTimestamp("last_login_at"));
        return u;
    }

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT * FROM sys_user WHERE username = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public User findById(long id) {
        String sql = "SELECT * FROM sys_user WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            rs = ps.executeQuery();
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long insert(User user) {
        String sql = "INSERT INTO sys_user (username, password_hash, salt, nickname, role, stage, email, textbook_edition, study_goal, status) VALUES (?,?,?,?,?,?,?,?,?,1)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getSalt());
            ps.setString(4, user.getNickname());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getStage());
            ps.setString(7, user.getEmail());
            ps.setString(8, user.getTextbookEdition());
            ps.setString(9, user.getStudyGoal());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                long id = rs.getLong(1);
                user.setId(id);
                return id;
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("新增用户失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void updateAvatar(long id, String avatarPath) {
        String sql = "UPDATE sys_user SET avatar_path = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, avatarPath);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新用户头像失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void updateLastLogin(long id) {
        String sql = "UPDATE sys_user SET last_login_at = NOW() WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新登录时间失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    private String adminWhere(String role, Integer status, String keyword, java.util.List<Object> params) {
        StringBuilder w = new StringBuilder(" WHERE 1=1 ");
        if (role != null && !role.isEmpty()) {
            w.append(" AND role = ? ");
            params.add(role);
        }
        if (status != null) {
            w.append(" AND status = ? ");
            params.add(status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            w.append(" AND (username LIKE ? OR nickname LIKE ? OR email LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return w.toString();
    }

    @Override
    public java.util.List<User> findForAdmin(String role, Integer status, String keyword, int limit, int offset) {
        java.util.List<Object> params = new java.util.ArrayList<>();
        String w = adminWhere(role, status, keyword, params);
        params.add(limit);
        params.add(offset);
        String sql = "SELECT * FROM sys_user " + w + " ORDER BY id DESC LIMIT ? OFFSET ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        java.util.List<User> list = new java.util.ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询用户列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long countForAdmin(String role, Integer status, String keyword) {
        java.util.List<Object> params = new java.util.ArrayList<>();
        String w = adminWhere(role, status, keyword, params);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT COUNT(*) FROM sys_user " + w);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计用户失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void updateStatus(long id, int status) {
        String sql = "UPDATE sys_user SET status = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, status);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新用户状态失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public long countByStatus(int status) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT COUNT(*) FROM sys_user WHERE status = ?");
            ps.setInt(1, status);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计用户状态失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
