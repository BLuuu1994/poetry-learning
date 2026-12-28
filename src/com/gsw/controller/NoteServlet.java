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

@WebServlet("/note")
public class NoteServlet extends HttpServlet {

    private final StudyService studyService = new StudyServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        User user = (User) session.getAttribute("loginUser");
        String redirect = WebUtil.param(req, "redirect");
        Integer poemId = null;
        int pid = WebUtil.intParam(req, "poemId", 0);
        if (pid > 0) poemId = pid;
        String quote = WebUtil.param(req, "quote");
        String content = WebUtil.param(req, "content");
        boolean isPublic = "1".equals(WebUtil.param(req, "isPublic"));
        try {
            studyService.addNote(user.getId(), poemId, quote, content, isPublic);
            WebUtil.flash(req, "笔记已保存", "success");
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        resp.sendRedirect(WebUtil.safeRedirect(req, redirect, "/mine"));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/mine");
    }
}
