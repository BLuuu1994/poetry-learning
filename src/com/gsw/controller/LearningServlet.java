package com.gsw.controller;

import com.gsw.bean.LearningRecord;
import com.gsw.bean.PoemLine;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.PoemService;
import com.gsw.service.StudyService;
import com.gsw.service.impl.PoemServiceImpl;
import com.gsw.service.impl.StudyServiceImpl;
import java.io.IOException;
import java.util.List;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 逐句学习进度（AJAX，返回 JSON）。未登录返回 needLogin，不跳转登录页。
 */
@WebServlet("/learning")
public class LearningServlet extends HttpServlet {

    private final PoemService poemService = new PoemServiceImpl();
    private final StudyService studyService = new StudyServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null) {
            resp.getWriter().write("{\"ok\":false,\"needLogin\":true}");
            return;
        }
        int poemId = WebUtil.intParam(req, "poemId", 0);
        int lineIndex = WebUtil.intParam(req, "line", 0);
        List<PoemLine> lines = poemId > 0 ? poemService.lines(poemId) : null;
        if (lines == null || lines.isEmpty()) {
            resp.getWriter().write("{\"ok\":false}");
            return;
        }
        studyService.recordPoemProgress(user.getId(), poemId, lineIndex, lines.size());
        LearningRecord record = studyService.findPoemRecord(user.getId(), poemId);
        int progress = record == null ? 0 : record.getProgressInt();
        resp.getWriter().write("{\"ok\":true,\"progress\":" + progress + ",\"total\":" + lines.size() + "}");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/home");
    }
}
