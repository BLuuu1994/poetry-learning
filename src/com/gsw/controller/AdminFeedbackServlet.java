package com.gsw.controller;

import com.gsw.bean.CourseComment;
import com.gsw.bean.Note;
import com.gsw.bean.PageBean;
import com.gsw.common.WebUtil;
import com.gsw.service.AdminService;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 管理员互动内容审核：课程评论 + 公开学习笔记。
 */
@WebServlet("/admin/feedback")
public class AdminFeedbackServlet extends HttpServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String auditStatus = WebUtil.param(req, "auditStatus");
        int cPage = Math.max(1, WebUtil.intParam(req, "cPage", 1));
        int nPage = Math.max(1, WebUtil.intParam(req, "nPage", 1));
        PageBean<CourseComment> comments = adminService.commentPage(auditStatus, null, cPage, 10);
        PageBean<Note> notes = adminService.notePage(auditStatus, nPage, 10);
        req.setAttribute("comments", comments);
        req.setAttribute("notes", notes);
        req.setAttribute("filterAuditStatus", auditStatus);
        req.setAttribute("adminTab", "feedback");
        req.setAttribute("activeNav", "admin");
        req.setAttribute("pageTitle", "评论与笔记审核 · 管理后台");
        req.getRequestDispatcher("/WEB-INF/jsp/admin/feedback.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = WebUtil.param(req, "action");
        long id = WebUtil.intParam(req, "id", 0);
        long adminId = currentAdminId(req);
        try {
            switch (action) {
                case "auditComment":
                    adminService.auditComment(id, "APPROVED".equals(WebUtil.param(req, "result")));
                    adminService.log(adminId, "COMMENT_AUDIT", "审核评论#" + id + " -> " + WebUtil.param(req, "result"), WebUtil.clientIp(req));
                    WebUtil.flash(req, "评论审核结果已更新", "success");
                    break;
                case "deleteComment":
                    adminService.deleteComment(id);
                    adminService.log(adminId, "COMMENT_DELETE", "删除评论#" + id, WebUtil.clientIp(req));
                    WebUtil.flash(req, "评论已删除", "success");
                    break;
                case "auditNote":
                    adminService.auditNote(id, "APPROVED".equals(WebUtil.param(req, "result")));
                    adminService.log(adminId, "NOTE_AUDIT", "审核公开笔记#" + id + " -> " + WebUtil.param(req, "result"), WebUtil.clientIp(req));
                    WebUtil.flash(req, "笔记审核结果已更新", "success");
                    break;
                case "deleteNote":
                    adminService.deleteNote(id);
                    adminService.log(adminId, "NOTE_DELETE", "删除公开笔记#" + id, WebUtil.clientIp(req));
                    WebUtil.flash(req, "笔记已删除", "success");
                    break;
                default:
                    WebUtil.flash(req, "未知的操作", "error");
            }
        } catch (Exception e) {
            WebUtil.flash(req, "操作失败：" + e.getMessage(), "error");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/feedback");
    }

    private long currentAdminId(HttpServletRequest req) {
        javax.servlet.http.HttpSession s = req.getSession(false);
        Object u = s == null ? null : s.getAttribute("loginUser");
        return u instanceof com.gsw.bean.User ? ((com.gsw.bean.User) u).getId() : 0L;
    }
}
