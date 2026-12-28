package com.gsw.dao.impl;

import com.gsw.dao.SearchLogDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SearchLogDaoImpl implements SearchLogDao {

    @Override
    public void insert(String keyword, Long userId, int hitCount) {
        String sql = "INSERT INTO search_log (keyword, user_id, hit_count) VALUES (?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, keyword);
            if (userId == null) ps.setNull(2, java.sql.Types.BIGINT); else ps.setLong(2, userId);
            ps.setInt(3, hitCount);
            ps.executeUpdate();
        } catch (SQLException e) {
            // 搜索日志失败不影响主流程
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
