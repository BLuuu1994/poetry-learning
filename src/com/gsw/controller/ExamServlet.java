package com.gsw.controller;

import com.gsw.bean.ExamResult;
import com.gsw.bean.Poem;
import com.gsw.bean.Question;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.DuplicateSubmitException;
import com.gsw.service.ExamService;
import com.gsw.service.PoemService;
import com.gsw.service.StudyService;
import com.gsw.service.impl.ExamServiceImpl;
import com.gsw.service.impl.PoemServiceImpl;
import com.gsw.service.impl.StudyServiceImpl;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
    private final StudyService studyService = new StudyServiceImpl();

    private String examPath(String mode, int poemId) {
        if ("wrong".equals(mode)) {
            return "/exam?mode=wrong" + (poemId > 0 ? "&poemId=" + poemId : "");
        }
        return "/exam?poemId=" + (poemId > 0 ? poemId : 13);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String mode = "wrong".equals(WebUtil.param(req, "mode")) ? "wrong" : "normal";
        HttpSession session = req.getSession(true);
        User user = (User) session.getAttribute("loginUser");

        if ("wrong".equals(mode) && user == null) {
            String back = req.getContextPath() + examPath(mode, WebUtil.intParam(req, "poemId", 0));
            resp.sendRedirect(req.getContextPath() + "/login?redirect=" + URLEncoder.encode(back, "UTF-8"));
            return;
        }

        int poemId = WebUtil.intParam(req, "poemId", "normal".equals(mode) ? 13 : 0);
        Poem poem = null;
        List<Question> questions;
        String scope;

        if ("normal".equals(mode)) {
            poem = poemService.detail(poemId);
            if (poem == null && WebUtil.param(req, "poemId").isEmpty()) {
                List<Poem> online = poemService.list("all", null, null, null, null, null, 1, 0);
                if (!online.isEmpty()) {
                    poemId = online.get(0).getId();
                    poem = online.get(0);
                }
            }
            if (poem == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                req.setAttribute("errorMsg", "未找到对应的练习");
                req.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(req, resp);
                return;
            }
            questions = examService.questions(poemId);
            scope = (user == null ? "anon" : String.valueOf(user.getId())) + ":" + poemId;
        } else {
            poem = poemId > 0 ? poemService.detail(poemId) : null;
            if (poem == null) {
                poem = new Poem();
                poem.setId(poemId);
                poem.setTitle(poemId > 0 ? "错题重练" : "全部错题重练");
            }
            questions = activeWrongQuestions(user.getId(), poemId, WebUtil.intParam(req, "questionId", 0));
            scope = user.getId() + ":wrong:" + poemId;
        }

        ExamResult result = null;
        Object r = session.getAttribute("examResult");
        if (r instanceof ExamResult) {
            result = (ExamResult) r;
            session.removeAttribute("examResult");
            // 交卷结果展示必须使用刚才实际作答的题目集（错题重练可能跨篇目）
            if (result.getQuestions() != null && mode.equals(result.getMode())) {
                questions = result.getQuestions();
            } else {
                result = null;
            }
        }

        String formToken = UUID.randomUUID().toString().replace("-", "");
        synchronized (session) {
            @SuppressWarnings("unchecked")
            LinkedHashMap<String, String> tokens = (LinkedHashMap<String, String>) session.getAttribute("examFormTokens");
            if (tokens == null) {
                tokens = new LinkedHashMap<>();
                session.setAttribute("examFormTokens", tokens);
            }
            tokens.put(formToken, scope);
            while (tokens.size() > 20) {
                String eldest = tokens.keySet().iterator().next();
                tokens.remove(eldest);
            }
        }

        req.setAttribute("formToken", formToken);
        req.setAttribute("poem", poem);
        req.setAttribute("examMode", mode);
        req.setAttribute("remainingWrong", user == null ? 0 : studyService.wrongCount(user.getId()));
        req.setAttribute("conqueredWrong", user == null ? 0 : studyService.conqueredWrongCount(user.getId()));
        req.setAttribute("questions", questions);
        req.setAttribute("examResult", result);
        req.setAttribute("activeNav", "exam");
        req.setAttribute("pageTitle", ("wrong".equals(mode) ? "错题重练" : "《" + poem.getTitle() + "》课后练习") + " · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/exam.jsp").forward(req, resp);
    }

    private List<Question> activeWrongQuestions(long userId, int filterPoemId, int singleQuestionId) {
        com.gsw.dao.QuestionDao qdao = new com.gsw.dao.impl.QuestionDaoImpl();
        List<Question> all = qdao.findActiveWrongByUser(userId, filterPoemId > 0 ? filterPoemId : null, 30);
        if (singleQuestionId > 0) {
            List<Question> filtered = new java.util.ArrayList<>();
            for (Question q : all) if (q.getId() == singleQuestionId) filtered.add(q);
            return filtered;
        }
        return all;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        String mode = "wrong".equals(WebUtil.param(req, "mode")) ? "wrong" : "normal";
        int poemId = WebUtil.intParam(req, "poemId", "normal".equals(mode) ? 13 : 0);
        String redirectPath = req.getContextPath() + examPath(mode, poemId);

        if (user == null) {
            WebUtil.flash(req, "请先登录后再交卷，我们会为你保存答题记录", "error");
            resp.sendRedirect(req.getContextPath() + "/login?redirect=" + URLEncoder.encode(redirectPath, "UTF-8"));
            return;
        }

        String formToken = WebUtil.param(req, "formToken");
        String expectedScope = "wrong".equals(mode) ? (user.getId() + ":wrong:" + poemId) : (user.getId() + ":" + poemId);
        boolean consumed = false;
        if (!formToken.isEmpty() && formToken.matches("^[A-Za-z0-9]{8,64}$")) {
            synchronized (session) {
                @SuppressWarnings("unchecked")
                Map<String, String> tokens = (Map<String, String>) session.getAttribute("examFormTokens");
                if (tokens != null && expectedScope.equals(tokens.get(formToken))) {
                    tokens.remove(formToken);
                    consumed = true;
                }
            }
        }
        if (!consumed) {
            WebUtil.flash(req, "该试卷已提交或表单已过期，请勿重复交卷（如需重新练习请重新进入试卷）", "error");
            resp.sendRedirect(redirectPath);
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
        int costSeconds = Math.min(Math.max(0, WebUtil.intParam(req, "costSeconds", 0)), 86400);
        try {
            if ("wrong".equals(mode)) {
                // 错题重练题目集由服务端按“最新作答”实时计算，忽略客户端夹带的其它题号
                List<Question> qs = activeWrongQuestions(user.getId(), poemId, 0);
                ExamResult result = examService.submitQuestions(user.getId(), qs, answers, costSeconds, formToken, "wrong");
                session.setAttribute("examResult", result);
                int left = studyService.wrongCount(user.getId());
                WebUtil.flash(req, "错题重练已交卷，客观题得分 " + result.getScore() + " / 80（答对 "
                        + result.getRightCount() + " / " + result.getObjectiveCount() + " 题）· 剩余待攻克 " + left + " 题", "success");
            } else {
                ExamResult result = examService.submit(user.getId(), poemId, answers, costSeconds, formToken);
                session.setAttribute("examResult", result);
                WebUtil.flash(req, "已交卷，客观题得分 " + result.getScore() + " / 80（简答题待批阅，不计入错题本）", "success");
            }
        } catch (DuplicateSubmitException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        } catch (RuntimeException e) {
            synchronized (session) {
                @SuppressWarnings("unchecked")
                Map<String, String> tokens = (Map<String, String>) session.getAttribute("examFormTokens");
                if (tokens != null) tokens.put(formToken, expectedScope);
            }
            WebUtil.flash(req, "交卷保存失败，请稍后重试", "error");
        }
        resp.sendRedirect(redirectPath);
    }
}
