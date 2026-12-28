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
        String sql = "SELECT ar.*, q.stem, q.type AS question_type, p.title AS poem_title "
                + "FROM answer_record ar JOIN question q ON ar.question_id = q.id "
                + "LEFT JOIN poem p ON q.poem_id = p.id "
                + "WHERE ar.user_id = ? AND ar.is_correct = 0 AND q.type <> 'ESSAY' "
                + "ORDER BY ar.created_at DESC, ar.id DESC LIMIT 20";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<AnswerRecord> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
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
                list.add(r);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询错题失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public int countWrongByUser(long userId) {
        String sql = "SELECT COUNT(*) FROM answer_record ar JOIN question q ON ar.question_id = q.id "
                + "WHERE ar.user_id = ? AND ar.is_correct = 0 AND q.type <> 'ESSAY'";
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
            throw new RuntimeException("统计错题失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }
}
