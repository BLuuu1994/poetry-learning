package com.gsw.dao.impl;

import com.gsw.bean.OperationLog;
import com.gsw.dao.OperationLogDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class OperationLogDaoImpl implements OperationLogDao {

    @Override
    public void insert(Long userId, String action, String target, String ip) {
        String sql = "INSERT INTO operation_log (user_id, action, target, ip) VALUES (?,?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (userId == null) ps.setNull(1, Types.BIGINT); else ps.setLong(1, userId);
            ps.setString(2, action);
            ps.setString(3, target == null ? null : (target.length() > 100 ? target.substring(0, 100) : target));
            ps.setString(4, ip);
            ps.executeUpdate();
        } catch (SQLException e) {
            // 留痕失败不影响主业务，但必须可定位
            System.err.println("[OperationLog] 写入失败 action=" + action + " target=" + target + " err=" + e.getMessage());
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    private String where(String action, String keyword, List<Object> params) {
        StringBuilder w = new StringBuilder(" WHERE 1=1 ");
        if (action != null && !action.isEmpty()) {
            w.append(" AND o.action = ? ");
            params.add(action);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            w.append(" AND (o.target LIKE ? OR o.action LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        return w.toString();
    }

    @Override
    public List<OperationLog> find(String action, String keyword, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        String w = where(action, keyword, params);
        params.add(limit);
        params.add(offset);
        String sql = "SELECT o.*, COALESCE(NULLIF(u.nickname,''), u.username) AS user_name "
                + "FROM operation_log o LEFT JOIN sys_user u ON o.user_id = u.id " + w + " ORDER BY o.id DESC LIMIT ? OFFSET ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<OperationLog> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) {
                OperationLog o = new OperationLog();
                o.setId(rs.getLong("id"));
                long uid = rs.getLong("user_id");
                o.setUserId(rs.wasNull() ? null : uid);
                o.setUserName(rs.getString("user_name"));
                o.setAction(rs.getString("action"));
                o.setTarget(rs.getString("target"));
                o.setIp(rs.getString("ip"));
                o.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(o);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询操作日志失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long count(String action, String keyword) {
        List<Object> params = new ArrayList<>();
        String w = where(action, keyword, params);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT COUNT(*) FROM operation_log o " + w);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计操作日志失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
