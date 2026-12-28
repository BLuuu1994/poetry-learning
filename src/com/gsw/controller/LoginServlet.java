package com.gsw.controller;

import com.google.gson.Gson;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.UserService;
import com.gsw.service.impl.UserServiceImpl;
import com.gsw.util.TokenUtil;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private final UserService userService = new UserServiceImpl();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("loginUser") != null) {
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }
        req.setAttribute("redirect", WebUtil.param(req, "redirect"));
        req.setAttribute("pageTitle", "登录 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = WebUtil.param(req, "username");
        String password = req.getParameter("password");
        String redirect = WebUtil.param(req, "redirect");
        boolean json = wantsJson(req);

        User user = userService.login(username, password);
        if (user == null) {
            if (json) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("ok", false);
                body.put("message", "用户名或密码错误");
                writeJson(resp, 401, body);
                return;
            }
            req.setAttribute("error", "用户名或密码错误");
            req.setAttribute("username", username);
            req.setAttribute("redirect", redirect);
            req.setAttribute("pageTitle", "登录 · 诗词讲堂");
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
            return;
        }

        // 登录成功：签发令牌，写入数据库（摘要）并下发给客户端
        String token = userService.issueToken(user);
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute("loginUser", user);
        WebUtil.writeTokenCookie(req, resp, token, TokenUtil.expireSeconds());

        if (json) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("token", token);
            body.put("tokenType", "Bearer");
            body.put("expiresIn", TokenUtil.expireSeconds());
            Map<String, Object> u = new LinkedHashMap<>();
            u.put("id", user.getId());
            u.put("username", user.getUsername());
            u.put("nickname", user.getDisplayName());
            u.put("role", user.getRole());
            u.put("stage", user.getStage());
            body.put("user", u);
            writeJson(resp, 200, body);
            return;
        }

        WebUtil.flash(req, "登录成功，欢迎回来，" + user.getDisplayName(), "success");
        resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/home"));
    }

    private boolean wantsJson(HttpServletRequest req) {
        String accept = req.getHeader("Accept");
        if (accept != null && accept.contains("application/json")) return true;
        if ("XMLHttpRequest".equalsIgnoreCase(req.getHeader("X-Requested-With"))) return true;
        return "1".equals(req.getParameter("ajax"));
    }

    private void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(gson.toJson(body));
    }
}
