package com.gsw.dao;

import com.gsw.bean.CourseComment;
import java.util.List;

public interface CommentDao {
    long insert(long userId, int courseId, Long parentId, String content);
    List<CourseComment> findApprovedByCourse(int courseId, int limit);
    List<CourseComment> findForAdmin(String auditStatus, String keyword, int limit, int offset);
    long countForAdmin(String auditStatus, String keyword);
    void updateAudit(long id, String auditStatus);
    void delete(long id);
    long countByAudit(String auditStatus);
}
