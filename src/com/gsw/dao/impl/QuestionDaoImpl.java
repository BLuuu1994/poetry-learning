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
