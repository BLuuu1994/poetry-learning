package com.gsw.dao.impl;

import com.gsw.bean.StudyPlan;
import com.gsw.dao.StudyPlanDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class StudyPlanDaoImpl implements StudyPlanDao {

    private static final String SELECT_COLS =
            "SELECT sp.id, sp.user_id, sp.poem_id, sp.target_date, sp.status, sp.created_at, sp.finished_at, "
          + "COALESCE(p.title, '已删除篇目') AS poem_title, COALESCE(a.name, '') AS poem_author "
          + "FROM study_plan sp LEFT JOIN poem p ON p.id = sp.poem_id LEFT JOIN author a ON a.id = p.author_id ";

    private StudyPlan map(ResultSet rs) throws SQLException {
        StudyPlan p = new StudyPlan();
        p.setId(rs.getLong("id"));
        p.setUserId(rs.getLong("user_id"));
        p.setPoemId(rs.getInt("poem_id"));
        p.setTargetDate(rs.getDate("target_date"));
        p.setStatus(rs.getString("status"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        p.setFinishedAt(rs.getTimestamp("finished_at"));
        p.setPoemTitle(rs.getString("poem_title"));
        p.setPoemAuthor(rs.getString("poem_author"));
        return p;
    }

    @Override
    public List<StudyPlan> findByUser(long userId, int limit) {
        String sql = SELECT_COLS + "WHERE sp.user_id = ? ORDER BY CASE WHEN sp.status='DOING' THEN 0 ELSE 1 END, sp.target_date ASC, sp.id DESC LIMIT ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<StudyPlan> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询背诵计划失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int countDoing(long userId) {
        String sql = "SELECT COUNT(*) FROM study_plan WHERE user_id = ? AND status = 'DOING'";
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
            throw new RuntimeException("统计背诵计划失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public boolean existsDoing(long userId, int poemId) {
        String sql = "SELECT 1 FROM study_plan WHERE user_id = ? AND poem_id = ? AND status = 'DOING' LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, poemId);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            throw new RuntimeException("查询背诵计划失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long insert(StudyPlan p) {
        String sql = "INSERT INTO study_plan (user_id, poem_id, target_date, status) VALUES (?,?,?,'DOING')";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, p.getUserId());
            ps.setInt(2, p.getPoemId());
            ps.setDate(3, new Date(p.getTargetDate().getTime()));
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new RuntimeException("保存背诵计划失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public boolean updateStatusOwn(long id, long userId, String status) {
        String sql = "UPDATE study_plan SET status = ?, finished_at = IF(? = 'DONE', NOW(), NULL) WHERE id = ? AND user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, status);
            ps.setString(2, status);
            ps.setLong(3, id);
            ps.setLong(4, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新背诵计划失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
