package com.gsw.controller;

import com.gsw.bean.Tag;
import com.gsw.common.WebUtil;
import com.gsw.service.AdminService;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 标签管理：列表、新增、合并重复标签（同分类）、停用/启用。
 */
@WebServlet("/admin/tags")
public class AdminTagServlet extends HttpServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String category = WebUtil.param(req, "category");
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));
        com.gsw.bean.PageBean<Tag> pageBean = adminService.tagPage(category, page, 10);
        String base = req.getContextPath() + "/admin/tags?1=1" + (category.isEmpty() ? "" : "&category=" + category);
        req.setAttribute("pageBean", pageBean);
        req.setAttribute("pageBaseUrl", base + "&page=");
        req.setAttribute("filterCategory", category);
        req.setAttribute("allTags", adminService.allEnabledTags());
        req.setAttribute("adminTab", "tags");
        req.setAttribute("activeNav", "admin");
        req.setAttribute("pageTitle", "标签管理 · 管理后台");
        req.getRequestDispatcher("/WEB-INF/jsp/admin/tags.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = WebUtil.param(req, "action");
        try {
            if ("add".equals(action)) {
                adminService.addTag(WebUtil.param(req, "name"), WebUtil.param(req, "category"));
                WebUtil.flash(req, "标签已新增", "success");
            } else if ("merge".equals(action)) {
                int sourceId = WebUtil.intParam(req, "sourceId", 0);
                int targetId = WebUtil.intParam(req, "targetId", 0);
                adminService.mergeTag(sourceId, targetId);
                WebUtil.flash(req, "标签合并成功，诗文与课程关联已迁移，旧标签已停用", "success");
            } else if ("status".equals(action)) {
                adminService.setTagStatus(WebUtil.intParam(req, "id", 0), WebUtil.intParam(req, "status", 1));
                WebUtil.flash(req, "标签状态已更新", "success");
            }
        } catch (Exception e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/tags");
    }
}
