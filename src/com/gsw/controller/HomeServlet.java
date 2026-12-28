package com.gsw.controller;

import com.gsw.bean.Poem;
import com.gsw.service.PoemService;
import com.gsw.service.impl.PoemServiceImpl;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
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
        // 每日一诗：按当天日期在全部在线诗文中确定性轮换（同一天内固定、跨天自动更换，不写死具体 ID）
        Poem daily = pickDailyPoem();
        if (daily == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            req.setAttribute("errorMsg", "暂无上架诗文可供展示，请联系管理员上架内容");
            req.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(req, resp);
            return;
        }
        req.setAttribute("dailyPoem", daily);
        req.setAttribute("hotKeywords", poemService.hotKeywords(6));
        req.setAttribute("activeNav", "home");
        req.setAttribute("pageTitle", "诗词讲堂 · 古诗文讲解学习");
        req.getRequestDispatcher("/WEB-INF/jsp/home.jsp").forward(req, resp);
    }

    public static Poem pickDailyFrom(PoemService service, long epochDay) {
        int total = service.count("all", null, null, null, null, null);
        if (total <= 0) return null;
        int offset = (int) Math.floorMod(epochDay, (long) total);
        List<Poem> list = service.list("all", null, null, null, null, null, 1, offset);
        if (list != null && !list.isEmpty()) return list.get(0);
        // 极端情况下偏移记录刚被下架，兜底取第一篇在线诗文
        List<Poem> fallback = service.list("all", null, null, null, null, null, 1, 0);
        return fallback.isEmpty() ? null : fallback.get(0);
    }

    private Poem pickDailyPoem() {
        return pickDailyFrom(poemService, LocalDate.now().toEpochDay());
    }
}
