package com.gsw.controller;

import com.gsw.bean.PageBean;
import com.gsw.bean.Poem;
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
 * 管理员诗文内容管理：搜索（含下架篇目）、分页、编辑正文译文赏析名句（同步刷新 search_text）、上下架。
 */
@WebServlet("/admin/poems")
public class AdminPoemServlet extends HttpServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String view = WebUtil.param(req, "view");
        if ("edit".equals(view)) {
            int id = WebUtil.intParam(req, "id", 0);
            Poem poem = adminService.poemForAdmin(id);
            if (poem == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("poem", poem);
            req.setAttribute("pageTitle", "编辑诗文 · 管理后台");
        } else {
            String keyword = WebUtil.param(req, "keyword");
            String statusParam = WebUtil.param(req, "status");
            Integer status = statusParam.isEmpty() ? null : (statusParam.equals("1") ? 1 : 0);
            int page = Math.max(1, WebUtil.intParam(req, "page", 1));
            PageBean<Poem> pageBean = adminService.poemPage(keyword, status, page, 10);
            StringBuilder base = new StringBuilder(req.getContextPath() + "/admin/poems?1=1");
            if (!keyword.isEmpty()) base.append("&keyword=").append(enc(keyword));
            if (!statusParam.isEmpty()) base.append("&status=").append(statusParam);
            req.setAttribute("pageBean", pageBean);
            req.setAttribute("pageBaseUrl", base.toString() + "&page=");
            req.setAttribute("filterKeyword", keyword);
            req.setAttribute("filterStatus", statusParam);
            req.setAttribute("pageTitle", "诗文内容管理 · 管理后台");
        }
        req.setAttribute("adminTab", "poems");
        req.setAttribute("activeNav", "admin");
        req.getRequestDispatcher("edit".equals(view) ? "/WEB-INF/jsp/admin/poem_edit.jsp" : "/WEB-INF/jsp/admin/poems.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = WebUtil.param(req, "action");
        int id = WebUtil.intParam(req, "id", 0);
        try {
            if ("save".equals(action)) {
                adminService.updatePoem(currentUser(req), id, req.getParameter("title"), req.getParameter("famousLine"),
                        req.getParameter("translation"), req.getParameter("appreciation"), req.getParameter("background"));
                adminService.log(currentUser(req).getId(), "POEM_UPDATE", "编辑诗文#" + id + "《" + WebUtil.param(req, "title") + "》", WebUtil.clientIp(req));
                WebUtil.flash(req, "诗文内容已保存，检索列已同步更新", "success");
            } else if ("status".equals(action)) {
                int status = WebUtil.intParam(req, "status", 1);
                adminService.setPoemStatus(currentUser(req), id, status);
                adminService.log(currentUser(req).getId(), status == 1 ? "POEM_PUBLISH" : "POEM_OFFLINE",
                        (status == 1 ? "上架" : "下架") + "诗文#" + id, WebUtil.clientIp(req));
                WebUtil.flash(req, status == 1 ? "诗文已恢复上架" : "诗文已下架，前台不可见", "success");
            }
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        String back = WebUtil.param(req, "redirect");
        resp.sendRedirect(WebUtil.safeRedirect(req, back, "/admin/poems"));
    }

    private User currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (User) s.getAttribute("loginUser");
    }

    private String enc(String v) {
        try { return java.net.URLEncoder.encode(v, "UTF-8"); } catch (Exception e) { return v; }
    }
}
