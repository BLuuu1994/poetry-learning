package com.gsw.controller;

import com.gsw.common.WebUtil;
import com.gsw.service.UserService;
import com.gsw.service.impl.UserServiceImpl;
import java.io.IOException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String token = WebUtil.readToken(req);
        userService.revokeToken(token);
        WebUtil.clearTokenCookie(req, resp);

        HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        HttpSession fresh = req.getSession(true);
        fresh.setAttribute("flash", "你已安全退出");
        fresh.setAttribute("flashType", "success");
        resp.sendRedirect(req.getContextPath() + "/home");
    }
}
