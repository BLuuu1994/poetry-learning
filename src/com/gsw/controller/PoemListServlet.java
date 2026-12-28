package com.gsw.controller;

import com.gsw.bean.Poem;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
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

@WebServlet(urlPatterns = {"/library", "/required", "/extend"})
public class PoemListServlet extends HttpServlet {

    private final PoemService poemService = new PoemServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath(); // /library /required /extend
        String scope = "/required".equals(path) ? "required" : ("/extend".equals(path) ? "extend" : "all");

        String dynasty = WebUtil.param(req, "dynasty");
        String genre = WebUtil.param(req, "genre");
        String stage = WebUtil.param(req, "stage");
        String keyword = WebUtil.param(req, "keyword");
        String book = WebUtil.param(req, "book");
        // 选择课本即进入课内范围，只显示该册诗词
        if (!book.isEmpty() && !"required".equals(scope)) {
            scope = "required";
            path = "/required";
        }

        int totalCount = poemService.count(scope, dynasty, genre, stage, keyword, book);
        int pageSize = 30;
        int totalPages = Math.max(1, (totalCount + pageSize - 1) / pageSize);
        int page = WebUtil.intParam(req, "page", 1);
        if (page < 1) page = 1;
        if (page > totalPages) page = totalPages;
        List<Poem> poems = poemService.list(scope, dynasty, genre, stage, keyword, book, pageSize, (page - 1) * pageSize);

        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (!keyword.isEmpty()) {
            poemService.recordSearch(keyword, user == null ? null : user.getId(), totalCount);
        }

        String heading;
        String sub;
        String label;
        if ("required".equals(scope)) {
            heading = "课内必学";
            sub = book.isEmpty()
                    ? "收录统编版（部编版）小学、初中、高中语文课本全部古诗词，可按课本册次筛选。"
                    : "当前课本：" + book + " · 只展示该册教材中的课内诗词。";
            label = book.isEmpty() ? "课内必学" : book;
        } else if ("extend".equals(scope)) {
            heading = "课外拓展";
            sub = "唐以前的古诗长河：诗经、楚辞、汉乐府、南北朝民歌与文人五言，按兴趣自由漫游。";
            label = "课外拓展";
        } else {
            heading = "诗文库";
            sub = "唐以前的古诗词，课内必学与课外拓展并置。按朝代、体裁、学段筛选，或直接搜名句。";
            label = "全部篇目";
        }

        req.setAttribute("pageMode", scope);
        req.setAttribute("scope", scope);
        req.setAttribute("listPath", path);
        req.setAttribute("listHeading", heading);
        req.setAttribute("listSub", sub);
        req.setAttribute("listLabel", label);
        req.setAttribute("poems", poems);
        req.setAttribute("totalCount", totalCount);
        req.setAttribute("page", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("pageSize", pageSize);
        req.setAttribute("dynasties", poemService.dynasties());
        req.setAttribute("genres", poemService.genres());
        req.setAttribute("stages", poemService.stages());
        req.setAttribute("books", poemService.books());
        String countScope = "all".equals(scope) ? "" : scope;
        req.setAttribute("dynastyCounts", poemService.dynastyCounts(countScope, book));
        req.setAttribute("genreCounts", poemService.genreCounts(countScope, book));
        req.setAttribute("stageCounts", poemService.stageCounts(countScope, book));
        req.setAttribute("countAll", poemService.countScope("all"));
        req.setAttribute("countRequired", poemService.countScope("required"));
        req.setAttribute("countExtend", poemService.countScope("extend"));
        req.setAttribute("filterDynasty", dynasty);
        req.setAttribute("filterGenre", genre);
        req.setAttribute("filterStage", stage);
        req.setAttribute("filterKeyword", keyword);
        req.setAttribute("filterBook", book);
        req.setAttribute("activeNav", "required".equals(scope) ? "required" : ("extend".equals(scope) ? "extend" : "library"));
        req.setAttribute("pageTitle", heading + " · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/poem_list.jsp").forward(req, resp);
    }
}
