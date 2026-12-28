package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.CourseService;
import com.gsw.service.impl.CourseServiceImpl;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/teacher")
public class TeacherServlet extends HttpServlet {

    private final CourseService courseService = new CourseServiceImpl();

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private boolean canManage(User user) {
        return user != null && ("TEACHER".equals(user.getRole()) || "ADMIN".equals(user.getRole()));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = currentUser(req);
        if (!canManage(user)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.setAttribute("forbiddenMsg", "教师工作台仅对教师与管理员开放，学生账号可前往「我的学习」查看进度");
            req.getRequestDispatcher("/WEB-INF/jsp/403.jsp").forward(req, resp);
            return;
        }
        List<Course> courses;
        if ("ADMIN".equals(user.getRole())) {
            courses = courseService.findAll(user.getId());
        } else {
            courses = courseService.findByTeacher(user.getId(), user.getId());
        }
        int published = 0;
        int pending = 0;
        int rejected = 0;
        int totalView = 0;
        for (Course c : courses) {
            if (c.isPubliclyVisible()) published++;
            if ("PENDING".equals(c.getAuditStatus()) && "PUBLISHED".equals(c.getStatus())) pending++;
            if ("REJECTED".equals(c.getAuditStatus())) rejected++;
            totalView += c.getViewCount();
        }
        req.setAttribute("courses", courses);
        req.setAttribute("courseCount", courses.size());
        req.setAttribute("publishedCount", published);
        req.setAttribute("pendingCount", pending);
        req.setAttribute("rejectedCount", rejected);
        req.setAttribute("totalView", totalView);
        req.setAttribute("pendingEssayCount", new com.gsw.dao.impl.AnswerDaoImpl().countEssaysForTeacher(true));
        req.setAttribute("activeNav", "teacher");
        req.setAttribute("pageTitle", "教师工作台 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/teacher.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        if (!canManage(user)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String action = WebUtil.param(req, "action");
        int courseId = WebUtil.intParam(req, "courseId", 0);
        try {
            if ("status".equals(action) && courseId > 0) {
                String status = WebUtil.param(req, "status");
                courseService.changeStatusByTeacher(user, courseId, action, status);
                String msg = "OFFLINE".equals(status) ? "课程已下架" : ("DRAFT".equals(status) ? "已转为草稿（前台不可见）" : "已提交审核，管理员审核通过后将公开展示");
                WebUtil.flash(req, msg, "success");
            } else if ("delete".equals(action) && courseId > 0) {
                String confirmTitle = WebUtil.param(req, "confirmTitle");
                courseService.deleteCourseByTeacher(user, courseId, confirmTitle);
                WebUtil.flash(req, "课程及其关联内容已删除", "success");
            } else {
                WebUtil.flash(req, "未知的操作类型", "error");
            }
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        resp.sendRedirect(req.getContextPath() + "/teacher");
    }
}
