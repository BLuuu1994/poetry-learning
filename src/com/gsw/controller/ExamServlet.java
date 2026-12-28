package com.gsw.controller;

import com.gsw.bean.ExamResult;
import com.gsw.bean.Poem;
import com.gsw.bean.Question;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.ExamService;
import com.gsw.service.PoemService;
import com.gsw.service.impl.ExamServiceImpl;
import com.gsw.service.impl.PoemServiceImpl;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/exam")
public class ExamServlet extends HttpServlet {

    private final ExamService examService = new ExamServiceImpl();
    private final PoemService poemService = new PoemServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int poemId = WebUtil.intParam(req, "poemId", 13);
        Poem poem = poemService.detail(poemId);
        if (poem == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            req.setAttribute("errorMsg", "未找到对应的练习");
            req.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(req, resp);
            return;
        }
        List<Question> questions = examService.questions(poemId);
        HttpSession session = req.getSession(false);
        ExamResult result = null;
        if (session != null) {
            Object r = session.getAttribute("examResult");
            if (r instanceof ExamResult) {
                result = (ExamResult) r;
                session.removeAttribute("examResult");
            }
        }
        req.setAttribute("poem", poem);
        req.setAttribute("questions", questions);
        req.setAttribute("examResult", result);
        req.setAttribute("activeNav", "exam");
        req.setAttribute("pageTitle", "《" + poem.getTitle() + "》课后练习 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/exam.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        int poemId = WebUtil.intParam(req, "poemId", 13);
        if (user == null) {
            WebUtil.flash(req, "请先登录后再交卷，我们会为你保存答题记录", "error");
            String target = req.getContextPath() + "/exam?poemId=" + poemId;
            resp.sendRedirect(req.getContextPath() + "/login?redirect=" + URLEncoder.encode(target, "UTF-8"));
            return;
        }
        Map<Integer, String> answers = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> entry : req.getParameterMap().entrySet()) {
            String name = entry.getKey();
            if (name.startsWith("q_")) {
                try {
                    int qid = Integer.parseInt(name.substring(2));
                    String[] values = entry.getValue();
                    answers.put(qid, values != null && values.length > 0 ? values[0] : "");
                } catch (NumberFormatException ignored) {
                }
            }
        }
        ExamResult result = examService.submit(user.getId(), poemId, answers);
        req.getSession().setAttribute("examResult", result);
        WebUtil.flash(req, "已交卷，客观题得分 " + result.getScore() + " / 80", "success");
        resp.sendRedirect(req.getContextPath() + "/exam?poemId=" + poemId);
    }
}
