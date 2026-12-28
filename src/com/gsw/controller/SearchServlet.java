package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.Poem;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.dao.CourseDao;
import com.gsw.dao.impl.CourseDaoImpl;
import com.gsw.service.PoemService;
import com.gsw.service.impl.PoemServiceImpl;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 统一搜索入口：诗文 + 课程双标签页，支持相关度排序、筛选、分页与输入联想。
 */
@WebServlet("/search")
public class SearchServlet extends HttpServlet {

    private final PoemService poemService = new PoemServiceImpl();
    private final CourseDao courseDao = new CourseDaoImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String method = WebUtil.param(req, "method");
        if ("suggest".equals(method)) {
            handleSuggest(req, resp);
            return;
        }

        String rawQ = WebUtil.param(req, "q");
        if (rawQ.isEmpty()) rawQ = WebUtil.param(req, "keyword"); // 兼容旧链接参数
        String q = rawQ.trim();
        if (q.length() > 50) q = q.substring(0, 50);

        String tab = "course".equals(WebUtil.param(req, "tab")) ? "course" : "poem";
        String dynasty = WebUtil.param(req, "dynasty");
        String genre = WebUtil.param(req, "genre");
        String stage = WebUtil.param(req, "stage");
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));
        int pageSize = 12;

        long total = 0L;
        List<Poem> poems = null;
        List<Course> courses = null;
        long courseTotal = q.isEmpty() ? 0L : courseDao.countSearchPublic(q);

        if (!q.isEmpty()) {
            if ("course".equals(tab)) {
                int totalPages = Math.max(1, (int) ((courseTotal + pageSize - 1) / pageSize));
                if (page > totalPages) page = totalPages;
                courses = courseDao.searchPublic(q, pageSize, (page - 1) * pageSize);
                total = courseTotal;
            } else {
                total = poemService.countSearchRelevant(q, dynasty, genre, stage);
                int totalPages = Math.max(1, (int) ((total + pageSize - 1) / pageSize));
                if (page > totalPages) page = totalPages;
                poems = poemService.searchRelevant(q, dynasty, genre, stage, pageSize, (page - 1) * pageSize);
            }
            // 仅登录用户记搜索日志（防匿名刷库撑大 search_log）
            HttpSession session = req.getSession(false);
            User user = session == null ? null : (User) session.getAttribute("loginUser");
            if (user != null) {
                poemService.recordSearch(q, user.getId(), (int) Math.min(Integer.MAX_VALUE, total));
            }
        }

        req.setAttribute("q", q);
        req.setAttribute("tab", tab);
        req.setAttribute("poems", poems);
        req.setAttribute("courses", courses);
        req.setAttribute("totalCount", total);
        req.setAttribute("courseTotal", courseTotal);
        req.setAttribute("page", page);
        req.setAttribute("pageSize", pageSize);
        req.setAttribute("totalPages", Math.max(1, (int) ((total + pageSize - 1) / pageSize)));
        req.setAttribute("dynasties", poemService.dynasties());
        req.setAttribute("genres", poemService.genres());
        req.setAttribute("stages", poemService.stages());
        req.setAttribute("filterDynasty", dynasty);
        req.setAttribute("filterGenre", genre);
        req.setAttribute("filterStage", stage);
        req.setAttribute("hotKeywords", poemService.hotKeywords(6));
        List<Poem> hotPoems = poemService.findHot(6);
        req.setAttribute("hotPoems", hotPoems);
        // 无结果兜底：复用同一份热门列表前 3 条，避免重复查询
        List<Poem> fallbackPoems = q.isEmpty() ? null : hotPoems.subList(0, Math.min(3, hotPoems.size()));
        req.setAttribute("fallbackPoems", fallbackPoems);

        List<?> currentList = "course".equals(tab) ? courses : poems;
        req.setAttribute("pageBean", new com.gsw.bean.PageBean<>(currentList == null ? java.util.Collections.emptyList() : currentList, total, page, pageSize));
        StringBuilder pb = new StringBuilder(req.getContextPath()).append("/search?q=")
                .append(java.net.URLEncoder.encode(q, "UTF-8")).append("&tab=").append(tab).append("&page=");
        if (!dynasty.isEmpty()) pb.append("&dynasty=").append(java.net.URLEncoder.encode(dynasty, "UTF-8"));
        if (!genre.isEmpty()) pb.append("&genre=").append(java.net.URLEncoder.encode(genre, "UTF-8"));
        if (!stage.isEmpty()) pb.append("&stage=").append(java.net.URLEncoder.encode(stage, "UTF-8"));
        req.setAttribute("pageBaseUrl", pb.toString());

        req.setAttribute("activeNav", "");
        req.setAttribute("pageTitle", (q.isEmpty() ? "站内搜索" : q + " · 搜索结果") + " · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/search_result.jsp").forward(req, resp);
    }

    private void handleSuggest(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        String q = WebUtil.param(req, "q").trim();
        if (q.length() > 30) q = q.substring(0, 30);
        List<Poem> list = poemService.searchSuggest(q, 8);
        StringBuilder sb = new StringBuilder("{\"ok\":true,\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            Poem p = list.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"id\":").append(p.getId())
              .append(",\"title\":\"").append(jsonEsc(p.getTitle())).append("\"")
              .append(",\"author\":\"").append(jsonEsc(p.getAuthorName())).append("\"")
              .append(",\"label\":\"").append(jsonEsc(p.getTitle() + " · " + p.getAuthorName())).append("\"}");
        }
        sb.append("]}");
        resp.getWriter().write(sb.toString());
    }

    private static String jsonEsc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }
}
