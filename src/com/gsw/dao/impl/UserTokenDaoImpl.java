package com.gsw.dao.impl;

import com.gsw.dao.UserTokenDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;

public class UserTokenDaoImpl implements UserTokenDao {

    @Override
    public void insert(long userId, String tokenHash, Date expiresAt) {
        String sql = "INSERT INTO sys_user_token (user_id, token_hash, expires_at) VALUES (?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, tokenHash);
            ps.setTimestamp(3, new Timestamp(expiresAt.getTime()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("保存登录令牌失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public Long findUserId(String tokenHash) {
        String sql = "SELECT user_id FROM sys_user_token WHERE token_hash = ? AND expires_at > NOW() LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, tokenHash);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询登录令牌失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void delete(String tokenHash) {
        String sql = "DELETE FROM sys_user_token WHERE token_hash = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("注销登录令牌失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void deleteByUserId(long userId) {
        String sql = "DELETE FROM sys_user_token WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("吊销用户令牌失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public int deleteExpired() {
        String sql = "DELETE FROM sys_user_token WHERE expires_at <= NOW()";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("清理过期登录令牌失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
