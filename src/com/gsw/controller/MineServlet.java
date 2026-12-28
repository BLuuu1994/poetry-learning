package com.gsw.controller;

import com.gsw.bean.User;
import com.gsw.service.StudyService;
import com.gsw.service.impl.StudyServiceImpl;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/mine")
public class MineServlet extends HttpServlet {

    private final StudyService studyService = new StudyServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        User user = (User) session.getAttribute("loginUser");
        long userId = user.getId();

        int seconds = studyService.learnedSeconds(userId);
        double hours = Math.round(seconds / 360.0 * 10) / 10.0;

        req.setAttribute("learnedPoemCount", studyService.learnedPoemCount(userId));
        req.setAttribute("learnedHours", hours);
        req.setAttribute("wrongCount", studyService.wrongCount(userId));
        req.setAttribute("favoriteCount", studyService.favoriteCount(userId));
        req.setAttribute("records", studyService.records(userId));
        req.setAttribute("notes", studyService.notes(userId));
        req.setAttribute("wrongs", studyService.wrongs(userId));
        req.setAttribute("favorites", studyService.favorites(userId));
        req.setAttribute("activeNav", "mine");
        req.setAttribute("pageTitle", "我的学习 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/mine.jsp").forward(req, resp);
    }
}
