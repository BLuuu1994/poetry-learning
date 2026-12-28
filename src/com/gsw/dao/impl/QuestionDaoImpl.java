package com.gsw.dao.impl;

import com.gsw.bean.Question;
import com.gsw.bean.QuestionOption;
import com.gsw.dao.QuestionDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class QuestionDaoImpl implements QuestionDao {

    @Override
    public List<Question> findByPoem(int poemId) {
        String sql = "SELECT id, poem_id, course_id, type, stem, answer, analysis, difficulty, sort_no, status "
                + "FROM question WHERE poem_id = ? AND status = 1 ORDER BY sort_no ASC, id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Question> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, poemId);
            rs = ps.executeQuery();
            while (rs.next()) {
                Question q = new Question();
                q.setId(rs.getInt("id"));
                int poem = rs.getInt("poem_id");
                q.setPoemId(rs.wasNull() ? null : poem);
                int course = rs.getInt("course_id");
                q.setCourseId(rs.wasNull() ? null : course);
                q.setType(rs.getString("type"));
                q.setStem(rs.getString("stem"));
                q.setAnswer(rs.getString("answer"));
                q.setAnalysis(rs.getString("analysis"));
                q.setDifficulty(rs.getString("difficulty"));
                q.setSortNo(rs.getInt("sort_no"));
                q.setStatus(rs.getInt("status"));
                list.add(q);
            }
            for (Question q : list) {
                q.setOptions(findOptions(conn, q.getId()));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询题目失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private List<Question> loadByIdsWithConn(Connection conn, List<Integer> ids) throws SQLException {
        if (ids == null || ids.isEmpty()) return new ArrayList<>();
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) { if (i > 0) in.append(','); in.append('?'); }
        String sql = "SELECT q.id, q.poem_id, q.course_id, q.type, q.stem, q.answer, q.analysis, q.difficulty, q.sort_no, q.status, "
                + "p.title AS poem_title FROM question q LEFT JOIN poem p ON p.id = q.poem_id "
                + "WHERE q.status = 1 AND q.id IN (" + in + ")";
        PreparedStatement ps = null;
        ResultSet rs = null;
        java.util.Map<Integer, Question> byId = new java.util.HashMap<>();
        try {
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < ids.size(); i++) ps.setInt(i + 1, ids.get(i));
            rs = ps.executeQuery();
            while (rs.next()) {
                Question q = new Question();
                q.setId(rs.getInt("id"));
                int poem = rs.getInt("poem_id");
                q.setPoemId(rs.wasNull() ? null : poem);
                int course = rs.getInt("course_id");
                q.setCourseId(rs.wasNull() ? null : course);
                q.setType(rs.getString("type"));
                q.setStem(rs.getString("stem"));
                q.setAnswer(rs.getString("answer"));
                q.setAnalysis(rs.getString("analysis"));
                q.setDifficulty(rs.getString("difficulty"));
                q.setSortNo(rs.getInt("sort_no"));
                q.setStatus(rs.getInt("status"));
                q.setPoemTitle(rs.getString("poem_title"));
                byId.put(q.getId(), q);
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
        }
        List<Question> ordered = new ArrayList<>();
        for (Integer id : ids) {
            Question q = byId.get(id);
            if (q != null) {
                q.setOptions(findOptions(conn, q.getId()));
                ordered.add(q);
            }
        }
        return ordered;
    }

    @Override
    public List<Question> findByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return new ArrayList<>();
        Connection conn = null;
        try {
            conn = DbUtil.getConnection();
            return loadByIdsWithConn(conn, ids);
        } catch (SQLException e) {
            throw new RuntimeException("按 ID 查询题目失败", e);
        } finally {
            DbUtil.close(conn, null, null);
        }
    }

    @Override
    public List<Question> findActiveWrongByUser(long userId, Integer poemId, int limit) {
        String sql = "SELECT ar.question_id FROM answer_record ar "
                + "JOIN (SELECT question_id, MAX(id) AS max_id FROM answer_record WHERE user_id = ? GROUP BY question_id) latest "
                + "ON latest.max_id = ar.id "
                + "JOIN question q ON q.id = ar.question_id AND q.type <> 'ESSAY' AND q.status = 1 "
                + "WHERE ar.user_id = ? AND ar.is_correct = 0 "
                + (poemId != null && poemId > 0 ? " AND q.poem_id = ? " : "")
                + "ORDER BY ar.id DESC LIMIT ?";
        List<Integer> ids = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            int idx = 1;
            ps.setLong(idx++, userId);
            ps.setLong(idx++, userId);
            if (poemId != null && poemId > 0) ps.setInt(idx++, poemId);
            ps.setInt(idx, limit);
            rs = ps.executeQuery();
            while (rs.next()) ids.add(rs.getInt(1));
        } catch (SQLException e) {
            throw new RuntimeException("查询待攻克错题失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
        if (ids.isEmpty()) return new ArrayList<>();
        // 复用 findByIds 保持错题最近时间顺序（loadByIdsWithConn 内部已按传入顺序排列）
        return findByIds(ids);
    }

    private List<QuestionOption> findOptions(Connection conn, int questionId) throws SQLException {
        String sql = "SELECT id, question_id, label, content, is_correct, sort_no FROM question_option "
                + "WHERE question_id = ? ORDER BY sort_no ASC, id ASC";
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<QuestionOption> list = new ArrayList<>();
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, questionId);
            rs = ps.executeQuery();
            while (rs.next()) {
                QuestionOption o = new QuestionOption();
                o.setId(rs.getInt("id"));
                o.setQuestionId(rs.getInt("question_id"));
                o.setLabel(rs.getString("label"));
                o.setContent(rs.getString("content"));
                o.setIsCorrect(rs.getInt("is_correct"));
                o.setSortNo(rs.getInt("sort_no"));
                list.add(o);
            }
            return list;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
        }
    }
}
