package com.gsw.dao.impl;

import com.gsw.bean.Course;
import com.gsw.dao.CourseDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseDaoImpl implements CourseDao {

    private static final String BASE_SELECT =
            "SELECT c.id, c.title, c.type, c.teacher_id, COALESCE(NULLIF(u.nickname,''), u.username) AS teacher_name, "
          + "c.grade_stage, c.difficulty, c.summary, c.cover_path, c.handout, c.duration_sec, c.view_count, "
          + "c.status, c.sort_no "
          + "FROM course c JOIN sys_user u ON c.teacher_id = u.id ";

    private Course map(ResultSet rs) throws SQLException {
        Course c = new Course();
        c.setId(rs.getInt("id"));
        c.setTitle(rs.getString("title"));
        c.setType(rs.getString("type"));
        c.setTeacherId(rs.getLong("teacher_id"));
        c.setTeacherName(rs.getString("teacher_name"));
        c.setGradeStage(rs.getString("grade_stage"));
        c.setDifficulty(rs.getString("difficulty"));
        c.setSummary(rs.getString("summary"));
        c.setCoverPath(rs.getString("cover_path"));
        c.setHandout(rs.getString("handout"));
        c.setDurationSec(rs.getInt("duration_sec"));
        c.setViewCount(rs.getInt("view_count"));
        c.setStatus(rs.getString("status"));
        c.setSortNo(rs.getInt("sort_no"));
        return c;
    }

    private List<Course> query(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Course> list = new ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询课程失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<Course> findPublished(String stage) {
        if (stage != null && !stage.isEmpty()) {
            return query(BASE_SELECT + " WHERE c.status = 'PUBLISHED' AND c.grade_stage = ? ORDER BY c.sort_no ASC, c.id ASC", stage);
        }
        return query(BASE_SELECT + " WHERE c.status = 'PUBLISHED' ORDER BY c.sort_no ASC, c.id ASC");
    }

    @Override
    public List<Course> findAll() {
        return query(BASE_SELECT + " ORDER BY c.sort_no ASC, c.id ASC");
    }

    @Override
    public Course findById(int id) {
        List<Course> list = query(BASE_SELECT + " WHERE c.id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<Course> findByPoem(int poemId) {
        return query(BASE_SELECT + " JOIN course_poem cp ON cp.course_id = c.id WHERE cp.poem_id = ? AND c.status = 'PUBLISHED' ORDER BY cp.is_primary DESC, c.sort_no ASC", poemId);
    }

    @Override
    public List<Course> findByTeacher(long teacherId) {
        return query(BASE_SELECT + " WHERE c.teacher_id = ? ORDER BY c.sort_no ASC, c.id ASC", teacherId);
    }

    @Override
    public void incrementView(int id) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("UPDATE course SET view_count = view_count + 1 WHERE id = ?");
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新课程浏览量失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void updateStatus(int id, String status) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("UPDATE course SET status = ? WHERE id = ?");
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新课程状态失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
