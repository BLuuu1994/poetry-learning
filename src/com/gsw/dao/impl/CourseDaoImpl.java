package com.gsw.dao.impl;

import com.gsw.bean.Course;
import com.gsw.dao.CourseDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class CourseDaoImpl implements CourseDao {

    private static final String COLS =
            "c.id, c.title, c.type, c.teacher_id, COALESCE(NULLIF(u.nickname,''), u.username) AS teacher_name, "
          + "c.grade_stage, c.difficulty, c.summary, c.cover_path, c.handout, c.duration_sec, c.view_count, "
          + "c.status, c.sort_no, c.video_path, c.audio_path, c.textbook_edition, c.audit_status, c.audit_remark, c.audited_by, c.audited_at ";

    private static final String BASE_SELECT =
            "SELECT " + COLS
          + "FROM course c JOIN sys_user u ON c.teacher_id = u.id ";

    private static final String PUBLIC_ONLY = "c.status = 'PUBLISHED' AND c.audit_status = 'APPROVED' ";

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
        c.setVideoPath(rs.getString("video_path"));
        c.setAudioPath(rs.getString("audio_path"));
        c.setTextbookEdition(rs.getString("textbook_edition"));
        c.setAuditStatus(rs.getString("audit_status"));
        c.setAuditRemark(rs.getString("audit_remark"));
        long auditedBy = rs.getLong("audited_by");
        c.setAuditedBy(rs.wasNull() ? null : auditedBy);
        c.setAuditedAt(rs.getTimestamp("audited_at"));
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

    private static String escapeLike(String kw) {
        return kw.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private static String searchCourseWhere(String keyword, List<Object> params) {
        String like = "%" + escapeLike(keyword.trim()) + "%";
        params.add(like); params.add(like);
        return "c.title LIKE ? ESCAPE '!' OR c.summary LIKE ? ESCAPE '!'";
    }

    @Override
    public List<Course> searchPublic(String keyword, int limit, int offset) {
        List<Object> whereParams = new ArrayList<>();
        String where = searchCourseWhere(keyword, whereParams);
        // 外层子查询先算权重分页，避免对宽字段排序；占位顺序：CASE 1 个 → WHERE 2 个 → LIMIT/OFFSET
        String prefix = escapeLike(keyword.trim()) + "%";
        List<Object> params = new ArrayList<>();
        params.add(prefix);
        params.addAll(whereParams);
        params.add(limit); params.add(offset);
        String inner = "SELECT c.id, (CASE WHEN c.title LIKE ? ESCAPE '!' THEN 100 ELSE 30 END) AS rel_score "
                + "FROM course c WHERE " + PUBLIC_ONLY + " AND (" + where + ") "
                + "ORDER BY rel_score DESC, c.view_count DESC, c.id ASC LIMIT ? OFFSET ? ";
        String sql = BASE_SELECT + " JOIN ( " + inner + " ) s ON s.id = c.id ORDER BY s.rel_score DESC, c.view_count DESC, c.id ASC";
        return query(sql, params.toArray());
    }

    @Override
    public long countSearchPublic(String keyword) {
        List<Object> params = new ArrayList<>();
        String where = searchCourseWhere(keyword, params);
        String sql = "SELECT COUNT(*) FROM course c WHERE " + PUBLIC_ONLY + " AND (" + where + ")";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (java.sql.SQLException e) {
            throw new RuntimeException("统计课程搜索结果失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public List<Course> findPublished(String stage) {
        return findPublished(stage, null);
    }

    @Override
    public List<Course> findPublished(String stage, String type) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE ").append(PUBLIC_ONLY);
        List<Object> params = new ArrayList<>();
        if (stage != null && !stage.isEmpty()) {
            sql.append(" AND c.grade_stage = ? ");
            params.add(stage);
        }
        if (type != null && !type.isEmpty()) {
            sql.append(" AND c.type = ? ");
            params.add(type);
        }
        sql.append(" ORDER BY c.sort_no ASC, c.id ASC ");
        return query(sql.toString(), params.toArray());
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
        return query(BASE_SELECT + " JOIN course_poem cp ON cp.course_id = c.id WHERE cp.poem_id = ? AND "
                + PUBLIC_ONLY + " ORDER BY cp.is_primary DESC, c.sort_no ASC", poemId);
    }

    @Override
    public List<Course> findByTeacher(long teacherId) {
        return query(BASE_SELECT + " WHERE c.teacher_id = ? ORDER BY c.id DESC, c.sort_no ASC", teacherId);
    }

    @Override
    public void incrementView(int id) {
        execute("UPDATE course SET view_count = view_count + 1 WHERE id = ?", id);
    }

    @Override
    public void updateStatus(int id, String status) {
        execute("UPDATE course SET status = ? WHERE id = ?", status, id);
    }

    @Override
    public int insert(Course c) {
        String sql = "INSERT INTO course (title, type, teacher_id, grade_stage, textbook_edition, difficulty, summary, "
                + "cover_path, video_path, audio_path, handout, duration_sec, status, sort_no, search_text, audit_status, audit_remark) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, c.getTitle());
            ps.setString(2, c.getType());
            ps.setLong(3, c.getTeacherId());
            ps.setString(4, c.getGradeStage());
            ps.setString(5, c.getTextbookEdition());
            ps.setString(6, c.getDifficulty());
            ps.setString(7, c.getSummary());
            ps.setString(8, c.getCoverPath());
            ps.setString(9, c.getVideoPath());
            ps.setString(10, c.getAudioPath());
            ps.setString(11, c.getHandout());
            ps.setInt(12, c.getDurationSec());
            ps.setString(13, c.getStatus());
            ps.setInt(14, c.getSortNo());
            ps.setString(15, c.getSearchText());
            ps.setString(16, c.getAuditStatus() == null ? "PENDING" : c.getAuditStatus());
            ps.setString(17, c.getAuditRemark());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("新建课程失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void update(Course c) {
        String sql = "UPDATE course SET title=?, type=?, grade_stage=?, textbook_edition=?, difficulty=?, summary=?, "
                + "cover_path=?, video_path=?, audio_path=?, handout=?, duration_sec=?, status=?, sort_no=?, search_text=? WHERE id=?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, c.getTitle());
            ps.setString(2, c.getType());
            ps.setString(3, c.getGradeStage());
            ps.setString(4, c.getTextbookEdition());
            ps.setString(5, c.getDifficulty());
            ps.setString(6, c.getSummary());
            ps.setString(7, c.getCoverPath());
            ps.setString(8, c.getVideoPath());
            ps.setString(9, c.getAudioPath());
            ps.setString(10, c.getHandout());
            ps.setInt(11, c.getDurationSec());
            ps.setString(12, c.getStatus());
            ps.setInt(13, c.getSortNo());
            ps.setString(14, c.getSearchText());
            ps.setInt(15, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新课程失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void submitForReview(int id) {
        execute("UPDATE course SET status = 'PUBLISHED', audit_status = 'PENDING' WHERE id = ?", id);
    }

    @Override
    public void updateAudit(int id, String auditStatus, String remark, Long adminId, String status) {
        String sql = "UPDATE course SET audit_status = ?, audit_remark = ?, audited_by = ?, audited_at = NOW(), status = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, auditStatus);
            ps.setString(2, remark);
            if (adminId == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, adminId);
            ps.setString(4, status);
            ps.setInt(5, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新课程审核结果失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public List<Integer> findCoursePoemIds(int courseId) {
        List<Integer> ids = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT poem_id FROM course_poem WHERE course_id = ? ORDER BY is_primary DESC, poem_id ASC");
            ps.setInt(1, courseId);
            rs = ps.executeQuery();
            while (rs.next()) ids.add(rs.getInt(1));
            return ids;
        } catch (SQLException e) {
            throw new RuntimeException("查询课程关联诗文失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void replaceCoursePoems(int courseId, List<Integer> poemIds, Integer primaryPoemId) {
        Connection conn = null;
        try {
            conn = DbUtil.getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM course_poem WHERE course_id = ?")) {
                del.setInt(1, courseId);
                del.executeUpdate();
            }
            if (poemIds != null && !poemIds.isEmpty()) {
                String insertSql = "INSERT IGNORE INTO course_poem (course_id, poem_id, is_primary) VALUES (?,?,?)";
                try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                    for (Integer pid : poemIds) {
                        if (pid == null || pid <= 0) continue;
                        ins.setInt(1, courseId);
                        ins.setInt(2, pid);
                        ins.setInt(3, primaryPoemId != null && primaryPoemId.equals(pid) ? 1 : 0);
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
            }
            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("保存课程关联诗文失败", e);
        } finally {
            DbUtil.close(conn, null);
        }
    }

    @Override
    public List<Long> deleteCascade(int id) {
        List<Long> attachmentIds = new ArrayList<>();
        Connection conn = null;
        try {
            conn = DbUtil.getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement q = conn.prepareStatement(
                    "SELECT id FROM attachment WHERE biz_id = ? AND biz_type IN ('VIDEO','AUDIO','COVER')")) {
                q.setInt(1, id);
                try (ResultSet rs = q.executeQuery()) {
                    while (rs.next()) attachmentIds.add(rs.getLong(1));
                }
            }
            try (PreparedStatement d1 = conn.prepareStatement("DELETE FROM comment WHERE course_id = ?")) {
                d1.setInt(1, id);
                d1.executeUpdate();
            }
            try (PreparedStatement d2 = conn.prepareStatement("DELETE FROM note WHERE course_id = ?")) {
                d2.setInt(1, id);
                d2.executeUpdate();
            }
            try (PreparedStatement d3 = conn.prepareStatement("DELETE FROM course WHERE id = ?")) {
                d3.setInt(1, id);
                d3.executeUpdate();
            }
            if (!attachmentIds.isEmpty()) {
                try (PreparedStatement d4 = conn.prepareStatement("DELETE FROM attachment WHERE id = ?")) {
                    for (Long attId : attachmentIds) {
                        d4.setLong(1, attId);
                        d4.addBatch();
                    }
                    d4.executeBatch();
                }
            }
            conn.commit();
            return attachmentIds;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("删除课程失败", e);
        } finally {
            DbUtil.close(conn, null);
        }
    }

    private String adminWhere(String status, String auditStatus, String type, String keyword, List<Object> params) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        if (status != null && !status.isEmpty()) {
            where.append(" AND c.status = ? ");
            params.add(status);
        }
        if (auditStatus != null && !auditStatus.isEmpty()) {
            where.append(" AND c.audit_status = ? ");
            params.add(auditStatus);
        }
        if (type != null && !type.isEmpty()) {
            where.append(" AND c.type = ? ");
            params.add(type);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (c.title LIKE ? OR c.summary LIKE ? OR u.username LIKE ? OR u.nickname LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return where.toString();
    }

    @Override
    public List<Course> findForAdmin(String status, String auditStatus, String type, String keyword, int limit, int offset) {
        List<Object> params = new ArrayList<>();
        String where = adminWhere(status, auditStatus, type, keyword, params);
        params.add(limit);
        params.add(offset);
        return query(BASE_SELECT + where + " ORDER BY CASE WHEN c.audit_status = 'PENDING' THEN 0 ELSE 1 END, c.id DESC LIMIT ? OFFSET ?",
                params.toArray());
    }

    @Override
    public long countForAdmin(String status, String auditStatus, String type, String keyword) {
        List<Object> params = new ArrayList<>();
        String where = adminWhere(status, auditStatus, type, keyword, params);
        return count("SELECT COUNT(*) FROM course c JOIN sys_user u ON c.teacher_id = u.id " + where, params.toArray());
    }

    @Override
    public long countByAuditStatus(String auditStatus) {
        return count("SELECT COUNT(*) FROM course WHERE audit_status = ?", auditStatus);
    }

    private long count(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计课程失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private void execute(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("执行课程更新失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }
}
