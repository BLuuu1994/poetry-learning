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
            WebUtil.flash(req, "教师工作台仅对教师与管理员开放", "error");
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }
        List<Course> courses;
        if ("ADMIN".equals(user.getRole())) {
            courses = courseService.findAll(user.getId());
        } else {
            courses = courseService.findByTeacher(user.getId(), user.getId());
        }
        int published = 0;
        int totalView = 0;
        for (Course c : courses) {
            if ("PUBLISHED".equals(c.getStatus())) published++;
            totalView += c.getViewCount();
        }
        req.setAttribute("courses", courses);
        req.setAttribute("courseCount", courses.size());
        req.setAttribute("publishedCount", published);
        req.setAttribute("totalView", totalView);
        req.setAttribute("activeNav", "teacher");
        req.setAttribute("pageTitle", "教师工作台 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/teacher.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        if (!canManage(user)) {
            WebUtil.flash(req, "无权执行该操作", "error");
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }
        String action = WebUtil.param(req, "action");
        int courseId = WebUtil.intParam(req, "courseId", 0);
        if ("status".equals(action) && courseId > 0) {
            String status = WebUtil.param(req, "status");
            if (!"PUBLISHED".equals(status) && !"OFFLINE".equals(status) && !"DRAFT".equals(status)) {
                WebUtil.flash(req, "非法的课程状态", "error");
                resp.sendRedirect(req.getContextPath() + "/teacher");
                return;
            }
            Course course = courseService.detail(courseId, null);
            if (course == null || (!"ADMIN".equals(user.getRole()) && course.getTeacherId() != user.getId())) {
                WebUtil.flash(req, "无权操作该课程", "error");
                resp.sendRedirect(req.getContextPath() + "/teacher");
                return;
            }
            courseService.updateStatus(courseId, status);
            WebUtil.flash(req, "课程状态已更新为「" + ("PUBLISHED".equals(status) ? "已发布" : ("OFFLINE".equals(status) ? "已下架" : "草稿")) + "」", "success");
        }
        resp.sendRedirect(req.getContextPath() + "/teacher");
    }
}
