package com.gsw.controller;

import com.gsw.bean.PageBean;
import com.gsw.bean.OperationLog;
import com.gsw.common.WebUtil;
import com.gsw.service.AdminService;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 系统维护：敏感词库（即时生效）与操作日志留痕查询。
 */
@WebServlet("/admin/system")
public class AdminSystemServlet extends HttpServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int logPage = Math.max(1, WebUtil.intParam(req, "page", 1));
        String keyword = WebUtil.param(req, "keyword");
        PageBean<OperationLog> logs = adminService.logPage(null, keyword, logPage, 10);
        req.setAttribute("words", adminService.sensitiveWords());
        req.setAttribute("logs", logs);
        String base = req.getContextPath() + "/admin/system?1=1" + (keyword.isEmpty() ? "" : "&keyword=" + keyword);
        req.setAttribute("pageBaseUrl", base + "&page=");
        req.setAttribute("filterKeyword", keyword);
        req.setAttribute("adminTab", "system");
        req.setAttribute("activeNav", "admin");
        req.setAttribute("pageTitle", "敏感词与操作日志 · 管理后台");
        req.getRequestDispatcher("/WEB-INF/jsp/admin/system.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = WebUtil.param(req, "action");
        try {
            if ("wordAdd".equals(action)) {
                String word = WebUtil.param(req, "word");
                int level = WebUtil.intParam(req, "level", 1);
                adminService.addSensitiveWord(word, level);
                adminService.log(currentAdminId(req), "SENSITIVE_ADD", "新增敏感词「" + word + "」（level " + level + "）", WebUtil.clientIp(req));
                WebUtil.flash(req, "敏感词已添加并立即生效", "success");
            } else if ("wordDelete".equals(action)) {
                long id = WebUtil.intParam(req, "id", 0);
                adminService.removeSensitiveWord(id);
                adminService.log(currentAdminId(req), "SENSITIVE_DELETE", "删除敏感词ID#" + id, WebUtil.clientIp(req));
                WebUtil.flash(req, "敏感词已移除", "success");
            }
        } catch (Exception e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/system");
    }

    private long currentAdminId(HttpServletRequest req) {
        javax.servlet.http.HttpSession s = req.getSession(false);
        Object u = s == null ? null : s.getAttribute("loginUser");
        return u instanceof com.gsw.bean.User ? ((com.gsw.bean.User) u).getId() : 0L;
    }
}
