package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.PageBean;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.AdminService;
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

/**
 * 管理员课程与视频审核管理。
 * /admin/courses：列表；/admin/course/detail：单课审核详情（视频预览 + 关联诗文 + 审核表单）。
 */
@WebServlet(urlPatterns = {"/admin/courses", "/admin/course/detail"})
public class AdminCourseServlet extends HttpServlet {

    private final CourseService courseService = new CourseServiceImpl();
    private final AdminService adminService = new AdminService();
    private final com.gsw.service.PoemService poemService = new com.gsw.service.impl.PoemServiceImpl();

    private String ip(HttpServletRequest req) { return WebUtil.clientIp(req); }
    private Long uid(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        User u = s == null ? null : (User) s.getAttribute("loginUser");
        return u == null ? null : u.getId();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/admin/course/detail".equals(path)) {
            int id = WebUtil.intParam(req, "id", 0);
            Course course = courseService.detail(id, null);
            if (course == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("course", course);
            req.setAttribute("coursePoems", poemService.findByCourse(id));
            req.setAttribute("adminTab", "courses");
            req.setAttribute("activeNav", "admin");
            req.setAttribute("pageTitle", "课程审核详情 · 管理后台");
            req.getRequestDispatcher("/WEB-INF/jsp/admin/course_detail.jsp").forward(req, resp);
            return;
        }

        String status = WebUtil.param(req, "status");
        String auditStatus = WebUtil.param(req, "auditStatus");
        String type = WebUtil.param(req, "type");
        String keyword = WebUtil.param(req, "keyword");
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));
        PageBean<Course> pageBean = courseService.adminPage(status, auditStatus, type, keyword, page, 10);

        StringBuilder base = new StringBuilder(req.getContextPath() + "/admin/courses?1=1");
        if (!status.isEmpty()) base.append("&status=").append(enc(status));
        if (!auditStatus.isEmpty()) base.append("&auditStatus=").append(enc(auditStatus));
        if (!type.isEmpty()) base.append("&type=").append(enc(type));
        if (!keyword.isEmpty()) base.append("&keyword=").append(enc(keyword));

        req.setAttribute("pageBean", pageBean);
        req.setAttribute("pageBaseUrl", base.toString() + "&page=");
        req.setAttribute("filterStatus", status);
        req.setAttribute("filterAuditStatus", auditStatus);
        req.setAttribute("filterType", type);
        req.setAttribute("filterKeyword", keyword);
        req.setAttribute("adminTab", "courses");
        req.setAttribute("activeNav", "admin");
        req.setAttribute("pageTitle", "课程与视频审核 · 管理后台");
        req.getRequestDispatcher("/WEB-INF/jsp/admin/courses.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = WebUtil.param(req, "action");
        int courseId = WebUtil.intParam(req, "courseId", 0);
        try {
            Course course = courseService.detail(courseId, null);
            switch (action) {
                case "approve":
                    courseService.reviewCourse(currentAdmin(req), courseId, true, WebUtil.param(req, "remark"));
                    adminService.log(uid(req), "COURSE_APPROVE", "课程#" + courseId + "《" + (course == null ? "" : course.getTitle()) + "》审核通过", ip(req));
                    WebUtil.flash(req, "已通过课程《" + (course == null ? "" : course.getTitle()) + "》审核并上线", "success");
                    break;
                case "reject":
                    courseService.reviewCourse(currentAdmin(req), courseId, false, WebUtil.param(req, "remark"));
                    adminService.log(uid(req), "COURSE_REJECT", "驳回课程#" + courseId + "，原因：" + WebUtil.param(req, "remark"), ip(req));
                    WebUtil.flash(req, "已驳回该课程，驳回原因已反馈给教师", "success");
                    break;
                case "offline":
                    courseService.offlineByAdmin(currentAdmin(req), courseId, WebUtil.param(req, "reason"));
                    adminService.log(uid(req), "COURSE_OFFLINE", "下架课程#" + courseId + "，原因：" + WebUtil.param(req, "reason"), ip(req));
                    WebUtil.flash(req, "课程已下架，前台立即不可见", "success");
                    break;
                case "delete":
                    String confirmTitle = WebUtil.param(req, "confirmTitle");
                    if (course == null || !course.getTitle().equals(confirmTitle)) {
                        throw new IllegalArgumentException("输入的课程标题不匹配，未执行删除");
                    }
                    courseService.deleteByAdmin(currentAdmin(req), courseId);
                    WebUtil.flash(req, "违规课程已删除", "success");
                    break;
                default:
                    WebUtil.flash(req, "未知的操作类型", "error");
            }
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        String back = WebUtil.param(req, "redirect");
        resp.sendRedirect(WebUtil.safeRedirect(req, back, "/admin/courses"));
    }

    private User currentAdmin(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (User) s.getAttribute("loginUser");
    }

    private String enc(String v) {
        try { return java.net.URLEncoder.encode(v, "UTF-8"); } catch (Exception e) { return v; }
    }
}
