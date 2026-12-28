package com.gsw.controller;

import com.gsw.bean.ExamResult;
import com.gsw.bean.Poem;
import com.gsw.bean.Question;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.DuplicateSubmitException;
import com.gsw.service.ExamService;
import com.gsw.service.PoemService;
import com.gsw.service.impl.ExamServiceImpl;
import com.gsw.service.impl.PoemServiceImpl;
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

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int poemId = WebUtil.intParam(req, "poemId", 13);
        Poem poem = poemService.detail(poemId);
        if (poem == null && WebUtil.param(req, "poemId").isEmpty()) {
            // 默认练习篇目被下架时，回退到第一篇在线诗文而非直接 404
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
        List<Question> questions = examService.questions(poemId);
        HttpSession session = req.getSession(true);
        ExamResult result = null;
        Object r = session.getAttribute("examResult");
        if (r instanceof ExamResult) {
            result = (ExamResult) r;
            session.removeAttribute("examResult");
        }

        // 每次渲染新试卷生成一枚一次性 formToken（仅保留最近 20 枚防止会话膨胀）
        String formToken = UUID.randomUUID().toString().replace("-", "");
        User user = (User) session.getAttribute("loginUser");
        String scope = (user == null ? "anon" : String.valueOf(user.getId())) + ":" + poemId;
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

        String formToken = WebUtil.param(req, "formToken");
        String expectedScope = user.getId() + ":" + poemId;
        // 在会话锁内原子消费 formToken：刷新、双击、后退重放、并发双请求都只有一个能通过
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
            resp.sendRedirect(req.getContextPath() + "/exam?poemId=" + poemId);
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
            ExamResult result = examService.submit(user.getId(), poemId, answers, costSeconds, formToken);
            session.setAttribute("examResult", result);
            WebUtil.flash(req, "已交卷，客观题得分 " + result.getScore() + " / 80（简答题待批阅，不计入错题本）", "success");
        } catch (DuplicateSubmitException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        } catch (RuntimeException e) {
            // 非重复类的临时失败：恢复 formToken 允许用户重新提交
            synchronized (session) {
                @SuppressWarnings("unchecked")
                Map<String, String> tokens = (Map<String, String>) session.getAttribute("examFormTokens");
                if (tokens != null) tokens.put(formToken, expectedScope);
            }
            WebUtil.flash(req, "交卷保存失败，请稍后重试", "error");
        }
        resp.sendRedirect(req.getContextPath() + "/exam?poemId=" + poemId);
    }
}
