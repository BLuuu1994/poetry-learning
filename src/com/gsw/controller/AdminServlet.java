package com.gsw.controller;

import com.gsw.bean.OperationLog;
import com.gsw.service.AdminService;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 管理后台总览看板。
 */
@WebServlet(urlPatterns = {"/admin", "/admin/dashboard"})
public class AdminServlet extends HttpServlet {

    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long[] cards = adminService.countCards();
        req.setAttribute("c", cards);
        req.setAttribute("attachmentMb", String.format("%.1f", adminService.attachmentTotalBytes() / 1048576.0));
        req.setAttribute("poemTotal", adminService.poemTotalCount());
        List<OperationLog> logs = adminService.recentLogs(20);
        req.setAttribute("recentLogs", logs);
        req.setAttribute("activeNav", "admin");
        req.setAttribute("adminTab", "dashboard");
        req.setAttribute("pageTitle", "管理后台 · 总览看板");
        req.getRequestDispatcher("/WEB-INF/jsp/admin/dashboard.jsp").forward(req, resp);
    }
}
