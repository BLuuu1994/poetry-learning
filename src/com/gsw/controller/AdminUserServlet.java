package com.gsw.controller;

import com.gsw.bean.PageBean;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.AdminService;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 管理员用户管理：查询、分页、启用/禁用（禁用即吊销全部登录令牌，写操作日志）。
 */
@WebServlet("/admin/users")
public class AdminUserServlet extends HttpServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String role = WebUtil.param(req, "role");
        String statusParam = WebUtil.param(req, "status");
        Integer status = statusParam.isEmpty() ? null : (statusParam.equals("1") ? 1 : 0);
        String keyword = WebUtil.param(req, "keyword");
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));
        PageBean<User> pageBean = adminService.userPage(role, status, keyword, page, 10);
        StringBuilder base = new StringBuilder(req.getContextPath() + "/admin/users?1=1");
        if (!role.isEmpty()) base.append("&role=").append(enc(role));
        if (!statusParam.isEmpty()) base.append("&status=").append(statusParam);
        if (!keyword.isEmpty()) base.append("&keyword=").append(enc(keyword));
        req.setAttribute("pageBean", pageBean);
        req.setAttribute("pageBaseUrl", base.toString() + "&page=");
        req.setAttribute("filterRole", role);
        req.setAttribute("filterStatus", statusParam);
        req.setAttribute("filterKeyword", keyword);
        req.setAttribute("adminTab", "users");
        req.setAttribute("activeNav", "admin");
        req.setAttribute("pageTitle", "用户管理 · 管理后台");
        req.getRequestDispatcher("/WEB-INF/jsp/admin/users.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long userId = WebUtil.intParam(req, "userId", 0);
        boolean enable = WebUtil.intParam(req, "status", 0) == 1;
        try {
            HttpSession s = req.getSession(false);
            User admin = s == null ? null : (User) s.getAttribute("loginUser");
            adminService.setUserStatus(admin, userId, enable);
            adminService.log(admin.getId(), enable ? "USER_ENABLE" : "USER_DISABLE", (enable ? "启用" : "禁用") + "用户#" + userId, WebUtil.clientIp(req));
            WebUtil.flash(req, enable ? "用户已恢复启用" : "用户已禁用，其登录态已立即失效", "success");
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        String back = WebUtil.param(req, "redirect");
        resp.sendRedirect(WebUtil.safeRedirect(req, back, "/admin/users"));
    }

    private String enc(String v) {
        try { return java.net.URLEncoder.encode(v, "UTF-8"); } catch (Exception e) { return v; }
    }
}
