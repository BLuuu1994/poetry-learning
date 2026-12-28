package com.gsw.controller;

import com.gsw.bean.Poem;
import com.gsw.service.PoemService;
import com.gsw.service.impl.PoemServiceImpl;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/home")
public class HomeServlet extends HttpServlet {

    private final PoemService poemService = new PoemServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Poem daily = poemService.detail(13);
        if (daily == null) {
            daily = poemService.detail(1);
        }
        req.setAttribute("dailyPoem", daily);
        req.setAttribute("activeNav", "home");
        req.setAttribute("pageTitle", "诗词讲堂 · 古诗文讲解学习");
        req.getRequestDispatcher("/WEB-INF/jsp/home.jsp").forward(req, resp);
    }
}
