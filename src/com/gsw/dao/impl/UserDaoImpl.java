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
        String sql = "INSERT INTO sys_user (username, password_hash, salt, nickname, role, stage, email, status) VALUES (?,?,?,?,?,?,?,1)";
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
}
