package com.gsw.dao.impl;

import com.gsw.bean.AnswerRecord;
import com.gsw.dao.AnswerDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AnswerDaoImpl implements AnswerDao {

    private static final String INSERT_SQL =
            "INSERT INTO answer_record (user_id, question_id, paper_no, user_answer, is_correct, cost_seconds) VALUES (?,?,?,?,?,?)";

    @Override
    public void insert(AnswerRecord r) {
        List<AnswerRecord> one = new ArrayList<>();
        one.add(r);
        insertBatch(one);
    }

    @Override
    public void insertBatch(List<AnswerRecord> records) {
        if (records == null || records.isEmpty()) return;
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(INSERT_SQL);
            for (AnswerRecord r : records) {
                ps.setLong(1, r.getUserId());
                ps.setInt(2, r.getQuestionId());
                ps.setString(3, r.getPaperNo());
                ps.setString(4, r.getUserAnswer());
                ps.setInt(5, r.getIsCorrect());
                ps.setInt(6, r.getCostSeconds());
                ps.addBatch();
            }
            ps.executeBatch();
            conn.commit();
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {}
            }
            throw new RuntimeException("保存答题记录失败（已整体回滚）", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public List<AnswerRecord> findWrongByUser(long userId) {
        String sql = "SELECT ar.*, q.stem, q.type AS question_type, p.title AS poem_title, q.answer "
                + "FROM answer_record ar JOIN question q ON ar.question_id = q.id "
                + "JOIN (SELECT question_id, MAX(id) AS max_id FROM answer_record WHERE user_id = ? GROUP BY question_id) latest ON latest.max_id = ar.id "
                + "LEFT JOIN poem p ON q.poem_id = p.id "
                + "WHERE ar.user_id = ? AND ar.is_correct = 0 AND q.type <> 'ESSAY' AND q.status = 1 "
                + "ORDER BY ar.created_at DESC, ar.id DESC LIMIT 50";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<AnswerRecord> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapJoin(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询错题失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private AnswerRecord mapJoin(ResultSet rs) throws SQLException {
        AnswerRecord r = new AnswerRecord();
        r.setId(rs.getLong("id"));
        r.setUserId(rs.getLong("user_id"));
        r.setQuestionId(rs.getInt("question_id"));
        r.setPaperNo(rs.getString("paper_no"));
        r.setUserAnswer(rs.getString("user_answer"));
        r.setIsCorrect(rs.getInt("is_correct"));
        r.setCostSeconds(rs.getInt("cost_seconds"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setStem(rs.getString("stem"));
        r.setPoemTitle(rs.getString("poem_title"));
        r.setQuestionType(rs.getString("question_type"));
        r.setAnswer(rs.getString("answer"));
        try {
            r.setPoemId(rs.getInt("poem_id"));
            if (rs.wasNull()) r.setPoemId(null);
        } catch (SQLException ignored) {}
        try {
            int es = rs.getInt("essay_score");
            r.setEssayScore(rs.wasNull() ? null : es);
            r.setTeacherComment(rs.getString("teacher_comment"));
            long gb = rs.getLong("graded_by");
            r.setGradedBy(rs.wasNull() ? null : gb);
            r.setGradedAt(rs.getTimestamp("graded_at"));
        } catch (SQLException ignored) {}
        try { r.setStudentName(rs.getString("student_name")); } catch (SQLException ignored) {}
        return r;
    }

    private static final String LATEST_JOIN =
            "FROM answer_record ar JOIN question q ON ar.question_id = q.id "
          + "JOIN (SELECT question_id, MAX(id) AS max_id FROM answer_record WHERE user_id = ? GROUP BY question_id) latest ON latest.max_id = ar.id ";

    @Override
    public int countWrongByUser(long userId) {
        return countSql("SELECT COUNT(*) " + LATEST_JOIN + "WHERE ar.user_id = ? AND ar.is_correct = 0 AND q.type <> 'ESSAY' AND q.status = 1", userId, userId);
    }

    @Override
    public int countTotalWrongAttempts(long userId) {
        return countSql("SELECT COUNT(*) FROM answer_record ar JOIN question q ON ar.question_id = q.id "
                + "WHERE ar.user_id = ? AND ar.is_correct = 0 AND q.type <> 'ESSAY'", userId);
    }

    @Override
    public int countConqueredWrong(long userId) {
        String sql = "SELECT COUNT(*) " + LATEST_JOIN + "WHERE ar.is_correct = 1 AND q.type <> 'ESSAY' AND EXISTS "
                + "(SELECT 1 FROM answer_record x WHERE x.user_id = ar.user_id AND x.question_id = ar.question_id AND x.is_correct = 0)";
        return countSql(sql, userId);
    }

    private int countSql(String sql, long... ids) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < ids.length; i++) ps.setLong(i + 1, ids[i]);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计答题数据失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private static final String TEACHER_ESSAY_COLS =
            "SELECT ar.*, q.stem, q.answer, q.poem_id, q.type AS question_type, p.title AS poem_title, "
          + "COALESCE(NULLIF(u.nickname,''), u.username) AS student_name "
          + "FROM answer_record ar JOIN question q ON ar.question_id = q.id AND q.type = 'ESSAY' "
          + "LEFT JOIN poem p ON p.id = q.poem_id JOIN sys_user u ON u.id = ar.user_id ";

    @Override
    public List<AnswerRecord> findEssaysForTeacher(boolean pendingOnly, int limit, int offset) {
        String sql = TEACHER_ESSAY_COLS + (pendingOnly ? " WHERE ar.essay_score IS NULL " : " WHERE ar.essay_score IS NOT NULL ")
                + "ORDER BY ar.id DESC LIMIT ? OFFSET ?";
        List<AnswerRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapJoin(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询简答题批阅列表失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public long countEssaysForTeacher(boolean pendingOnly) {
        String sql = "SELECT COUNT(*) FROM answer_record ar JOIN question q ON ar.question_id = q.id AND q.type = 'ESSAY' "
                + (pendingOnly ? "WHERE ar.essay_score IS NULL" : "WHERE ar.essay_score IS NOT NULL");
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new RuntimeException("统计简答题数量失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public boolean gradeEssay(long id, int score, String comment, long graderId) {
        String sql = "UPDATE answer_record ar JOIN question q ON q.id = ar.question_id AND q.type = 'ESSAY' "
                + "SET ar.essay_score = ?, ar.teacher_comment = ?, ar.graded_by = ?, ar.graded_at = NOW() "
                + "WHERE ar.id = ? AND ar.essay_score IS NULL";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, score);
            ps.setString(2, comment);
            ps.setLong(3, graderId);
            ps.setLong(4, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("保存简答题批阅结果失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public List<AnswerRecord> findUserEssays(long userId, int limit) {
        String sql = TEACHER_ESSAY_COLS + " WHERE ar.user_id = ? ORDER BY ar.id DESC LIMIT ?";
        List<AnswerRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapJoin(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询我的简答记录失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<java.util.Map<String, Object>> findRecentPaperSummaries(long userId, int limit) {
        String sql = "SELECT ar.paper_no, MAX(ar.created_at) AS last_at, SUM(ar.cost_seconds) AS total_seconds, "
                + "COUNT(*) AS q_count, "
                + "SUM(CASE WHEN q.type <> 'ESSAY' AND ar.is_correct = 1 THEN 1 ELSE 0 END) AS right_cnt, "
                + "SUM(CASE WHEN q.type <> 'ESSAY' THEN 1 ELSE 0 END) AS obj_cnt, "
                + "SUM(CASE WHEN q.type = 'ESSAY' THEN 1 ELSE 0 END) AS essay_cnt "
                + "FROM answer_record ar JOIN question q ON q.id = ar.question_id "
                + "WHERE ar.user_id = ? GROUP BY ar.paper_no ORDER BY MAX(ar.id) DESC LIMIT ?";
        List<java.util.Map<String, Object>> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            rs = ps.executeQuery();
            while (rs.next()) {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("paperNo", rs.getString("paper_no"));
                m.put("lastAt", rs.getTimestamp("last_at"));
                m.put("totalSeconds", rs.getInt("total_seconds"));
                m.put("qCount", rs.getInt("q_count"));
                m.put("rightCnt", rs.getInt("right_cnt"));
                m.put("objCnt", rs.getInt("obj_cnt"));
                m.put("essayCnt", rs.getInt("essay_cnt"));
                list.add(m);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询交卷批次汇总失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
