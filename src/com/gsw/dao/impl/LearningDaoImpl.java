package com.gsw.dao.impl;

import com.gsw.bean.LearningRecord;
import com.gsw.dao.LearningDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LearningDaoImpl implements LearningDao {

    private LearningRecord map(ResultSet rs, boolean withJoin) throws SQLException {
        LearningRecord r = new LearningRecord();
        r.setId(rs.getLong("id"));
        r.setUserId(rs.getLong("user_id"));
        r.setTargetType(rs.getString("target_type"));
        r.setTargetId(rs.getInt("target_id"));
        r.setProgress(rs.getDouble("progress"));
        r.setLastPosition(rs.getInt("last_position"));
        r.setLearnedSeconds(rs.getInt("learned_seconds"));
        r.setFinished(rs.getInt("finished"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        if (withJoin) {
            r.setTargetTitle(rs.getString("target_title"));
            r.setTargetMeta(rs.getString("target_meta"));
        }
        return r;
    }

    @Override
    public LearningRecord findOne(long userId, String targetType, int targetId) {
        String sql = "SELECT * FROM learning_record WHERE user_id = ? AND target_type = ? AND target_id = ?";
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
            return rs.next() ? map(rs, false) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询学习记录失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<LearningRecord> findByUser(long userId) {
        String sql = "SELECT lr.*, "
                + "CASE lr.target_type WHEN 'POEM' THEN p.title WHEN 'COURSE' THEN c.title ELSE '学习内容' END AS target_title, "
                + "CASE lr.target_type "
                + " WHEN 'POEM' THEN CONCAT(COALESCE(d.name,''),' · ',COALESCE(p.grade_stage,'')) "
                + " WHEN 'COURSE' THEN CONCAT(COALESCE(u.nickname,''),' · ',COALESCE(c.grade_stage,''),' · 课程') "
                + " ELSE '' END AS target_meta "
                + "FROM learning_record lr "
                + "LEFT JOIN poem p ON lr.target_type = 'POEM' AND lr.target_id = p.id "
                + "LEFT JOIN dynasty d ON p.dynasty_id = d.id "
                + "LEFT JOIN course c ON lr.target_type = 'COURSE' AND lr.target_id = c.id "
                + "LEFT JOIN sys_user u ON c.teacher_id = u.id "
                + "WHERE lr.user_id = ? ORDER BY lr.updated_at DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<LearningRecord> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs, true));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询学习记录列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Map<Integer, Integer> findProgressMap(long userId, String targetType) {
        String sql = "SELECT target_id, progress FROM learning_record WHERE user_id = ? AND target_type = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Map<Integer, Integer> map = new HashMap<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, targetType);
            rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getInt(1), (int) Math.round(rs.getDouble(2)));
            return map;
        } catch (SQLException e) {
            throw new RuntimeException("查询进度失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void upsert(long userId, String targetType, int targetId, double progress, int lastPosition, int learnedSeconds, boolean finished) {
        String sql = "INSERT INTO learning_record (user_id, target_type, target_id, progress, last_position, learned_seconds, finished, updated_at) "
                + "VALUES (?,?,?,?,?,?,?,NOW()) "
                + "ON DUPLICATE KEY UPDATE progress = GREATEST(progress, VALUES(progress)), "
                + "last_position = GREATEST(last_position, VALUES(last_position)), "
                + "learned_seconds = learned_seconds + VALUES(learned_seconds), "
                + "finished = GREATEST(finished, VALUES(finished)), updated_at = NOW()";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, targetType);
            ps.setInt(3, targetId);
            ps.setDouble(4, progress);
            ps.setInt(5, lastPosition);
            ps.setInt(6, learnedSeconds);
            ps.setInt(7, finished ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新学习记录失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public int countByUserAndType(long userId, String targetType) {
        String sql = "SELECT COUNT(*) FROM learning_record WHERE user_id = ? AND target_type = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, targetType);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计学习记录失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int sumLearnedSeconds(long userId) {
        String sql = "SELECT COALESCE(SUM(learned_seconds), 0) FROM learning_record WHERE user_id = ?";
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
            throw new RuntimeException("统计学习时长失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void touchDaily(long userId, int extraSeconds) {
        String sql = "INSERT INTO learning_daily (user_id, stat_date, touch_count, learned_seconds) VALUES (?, CURDATE(), 1, ?) "
                + "ON DUPLICATE KEY UPDATE touch_count = touch_count + 1, learned_seconds = learned_seconds + VALUES(learned_seconds)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, Math.max(0, extraSeconds));
            ps.executeUpdate();
        } catch (SQLException e) {
            // 热力统计失败不阻断主业务流程
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public Map<String, Integer> findDailyCounts(long userId, int days) {
        String sql = "SELECT stat_date, touch_count FROM learning_daily WHERE user_id = ? "
                + "AND stat_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Map<String, Integer> map = new HashMap<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, days);
            rs = ps.executeQuery();
            while (rs.next()) {
                map.put(rs.getDate(1).toLocalDate().toString(), rs.getInt(2));
            }
            return map;
        } catch (SQLException e) {
            throw new RuntimeException("查询每日学习统计失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
