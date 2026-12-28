package com.gsw.dao;

import com.gsw.bean.Course;
import java.util.List;

public interface CourseDao {
    List<Course> findPublished(String stage);
    List<Course> findPublished(String stage, String type);
    /** 搜索已公开课程（按相关度排序） */
    List<Course> searchPublic(String keyword, int limit, int offset);
    long countSearchPublic(String keyword);
    List<Course> findAll();
    Course findById(int id);
    List<Course> findByPoem(int poemId);
    List<Course> findByTeacher(long teacherId);
    void incrementView(int id);
    void updateStatus(int id, String status);
    int insert(Course course);
    void update(Course course);
    void submitForReview(int id);
    void updateAudit(int id, String auditStatus, String remark, Long adminId, String status);
    List<Integer> findCoursePoemIds(int courseId);
    void replaceCoursePoems(int courseId, List<Integer> poemIds, Integer primaryPoemId);
    /** 删除课程及其关联数据（事务），返回已删除的附件 ID 列表 */
    List<Long> deleteCascade(int id);
    List<Course> findForAdmin(String status, String auditStatus, String type, String keyword, int limit, int offset);
    long countForAdmin(String status, String auditStatus, String type, String keyword);
    long countByAuditStatus(String auditStatus);
}
