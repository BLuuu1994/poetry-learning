package com.gsw.service;

import com.gsw.bean.Course;
import com.gsw.bean.PageBean;
import com.gsw.bean.User;
import java.util.List;

public interface CourseService {
    List<Course> listPublished(String stage, Long userId);
    List<Course> listPublished(String stage, String type, Long userId);
    Course detail(int id, Long userId);
    List<Course> findByPoem(int poemId);
    List<Course> findByTeacher(long teacherId, Long viewerId);
    List<Course> findAll(Long viewerId);
    void incrementView(int id);
    void updateStatus(int id, String status);

    /** 新建或更新课程（保存草稿或提交审核），返回课程 ID */
    int saveCourse(User operator, Course input, Long videoAttachmentId, Long audioAttachmentId, Long coverAttachmentId,
                   List<Integer> poemIds, Integer primaryPoemId, String submitMode);
    /** 教师侧状态操作：OFFLINE 下架、DRAFT 转草稿、SUBMIT 提交审核 */
    void changeStatusByTeacher(User operator, int courseId, String action, String targetStatus);
    void deleteCourseByTeacher(User operator, int courseId, String confirmTitle);
    void reviewCourse(User admin, int courseId, boolean approve, String remark);
    void offlineByAdmin(User admin, int courseId, String reason);
    void deleteByAdmin(User admin, int courseId);
    PageBean<Course> adminPage(String status, String auditStatus, String type, String keyword, int page, int pageSize);
    List<Integer> coursePoemIds(int courseId);
}
