package com.gsw.controller;

import com.gsw.bean.PageBean;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.dao.AnswerDao;
import com.gsw.dao.impl.AnswerDaoImpl;
import com.gsw.service.AdminService;
import com.gsw.service.SensitiveWordService;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 教师简答题在线批阅：0–20 分打分 + 评语，敏感词清洗，防重复批阅覆盖。
 */
@WebServlet("/teacher/grade")
public class TeacherGradeServlet extends HttpServlet {

    private final AnswerDao answerDao = new AnswerDaoImpl();
    private final SensitiveWordService wordService = new SensitiveWordService();
    private final AdminService adminService = new AdminService();

    private boolean allowed(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loginUser");
        if (user == null || (!"TEACHER".equals(user.getRole()) && !"ADMIN".equals(user.getRole()))) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.getRequestDispatcher("/WEB-INF/jsp/403.jsp").forward(req, resp);
            return false;
        }
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!allowed(req, resp)) return;
        String view = "graded".equals(WebUtil.param(req, "view")) ? "graded" : "pending";
        boolean pendingOnly = "pending".equals(view);
        long total = answerDao.countEssaysForTeacher(pendingOnly);
        int pageSize = 10;
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));
        int totalPages = Math.max(1, (int) ((total + pageSize - 1) / pageSize));
        if (page > totalPages) page = totalPages;

        List<com.gsw.bean.AnswerRecord> list = answerDao.findEssaysForTeacher(pendingOnly, pageSize, (page - 1) * pageSize);
        req.setAttribute("pageBean", new PageBean<>(list, total, page, pageSize));
        req.setAttribute("pageBaseUrl", req.getContextPath() + "/teacher/grade?view=" + view + "&page=");
        req.setAttribute("view", view);
        req.setAttribute("records", list);
        req.setAttribute("pendingEssayCount", answerDao.countEssaysForTeacher(true));
        req.setAttribute("activeNav", "teacher");
        req.setAttribute("pageTitle", "简答题批阅 · 教师工作台");
        req.getRequestDispatcher("/WEB-INF/jsp/teacher_grade.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!allowed(req, resp)) return;
        User user = (User) req.getSession().getAttribute("loginUser");
        String view = "graded".equals(WebUtil.param(req, "view")) ? "graded" : "pending";
        try {
            if (!"grade".equals(WebUtil.param(req, "action"))) {
                throw new IllegalArgumentException("不支持的操作");
            }
            long recordId = WebUtil.intParam(req, "recordId", 0);
            int score = WebUtil.intParam(req, "score", -1);
            if (recordId <= 0) throw new IllegalArgumentException("无效的答题记录");
            if (score < 0 || score > 20) throw new IllegalArgumentException("简答题得分必须在 0–20 分之间");
            String comment = WebUtil.param(req, "comment").trim();
            if (comment.length() > 480) throw new IllegalArgumentException("评语不能超过 480 字");
            comment = wordService.checkAndClean(comment);

            boolean ok = answerDao.gradeEssay(recordId, score, comment.isEmpty() ? null : comment, user.getId());
            if (!ok) {
                WebUtil.flash(req, "该简答题已被批阅或不存在，未重复覆盖", "error");
            } else {
                adminService.log(user.getId(), "GRADE_ESSAY", "answer_record#" + recordId + " score=" + score, WebUtil.clientIp(req));
                WebUtil.flash(req, "批阅已保存，学生端「成绩与批阅」立即可见", "success");
            }
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        } catch (RuntimeException e) {
            WebUtil.flash(req, "批阅保存失败，请稍后重试", "error");
        }
        resp.sendRedirect(req.getContextPath() + "/teacher/grade?view=" + view);
    }
}
