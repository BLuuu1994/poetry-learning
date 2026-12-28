package com.gsw.controller;

import com.gsw.common.WebUtil;
import com.gsw.service.UserService;
import com.gsw.service.impl.UserServiceImpl;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pageTitle", "注册 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = WebUtil.param(req, "username");
        String password = req.getParameter("password");
        String confirm = req.getParameter("confirmPassword");
        String nickname = WebUtil.param(req, "nickname");
        String stage = WebUtil.param(req, "stage");
        String email = WebUtil.param(req, "email");
        try {
            userService.register(username, password, confirm, nickname, stage, email);
            WebUtil.flash(req, "注册成功，请使用新账号登录", "success");
            resp.sendRedirect(req.getContextPath() + "/login");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("username", username);
            req.setAttribute("nickname", nickname);
            req.setAttribute("stage", stage);
            req.setAttribute("email", email);
            req.setAttribute("pageTitle", "注册 · 诗词讲堂");
            req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
        }
    }
}
