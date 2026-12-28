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
        if (!"POEM".equals(type) && !"COURSE".equals(type)) {
            WebUtil.flash(req, "不支持的收藏类型", "error");
            resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/home"));
            return;
        }
        if (targetId <= 0) {
            WebUtil.flash(req, "收藏对象不存在", "error");
            resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/home"));
            return;
        }
        boolean added = studyService.toggleFavorite(user.getId(), type, targetId);
        WebUtil.flash(req, added ? "已加入收藏" : "已取消收藏", "success");
        resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/home"));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/home");
    }
}
