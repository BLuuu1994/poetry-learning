package com.gsw.controller;

import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.StudyService;
import com.gsw.service.impl.StudyServiceImpl;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/favorite")
public class FavoriteServlet extends HttpServlet {

    private final StudyService studyService = new StudyServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        User user = (User) session.getAttribute("loginUser");
        String type = WebUtil.param(req, "targetType");
        int targetId = WebUtil.intParam(req, "targetId", 0);
        String redirect = WebUtil.param(req, "redirect");
        String accept = req.getHeader("Accept");
        boolean ajax = "XMLHttpRequest".equalsIgnoreCase(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        String err = null;
        if (!"POEM".equals(type) && !"COURSE".equals(type)) err = "不支持的收藏类型";
        else if (targetId <= 0) err = "收藏对象不存在";

        boolean added = false;
        if (err == null) {
            try {
                added = studyService.toggleFavorite(user.getId(), type, targetId);
            } catch (IllegalArgumentException e) {
                err = e.getMessage();
            }
        }

        if (ajax) {
            resp.setContentType("application/json;charset=UTF-8");
            if (err != null) {
                resp.setStatus(400);
                resp.getWriter().write("{\"ok\":false,\"message\":\"" + esc(err) + "\"}");
            } else {
                resp.getWriter().write("{\"ok\":true,\"fav\":" + added + ",\"message\":\"" + (added ? "已加入收藏" : "已取消收藏") + "\"}");
            }
            return;
        }

        if (err != null) {
            WebUtil.flash(req, err, "error");
            resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/home"));
            return;
        }
        WebUtil.flash(req, added ? "已加入收藏" : "已取消收藏", "success");
        resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/home"));
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/home");
    }
}
