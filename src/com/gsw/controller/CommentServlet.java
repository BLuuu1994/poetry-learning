package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.SensitiveWordService;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 课程评论提交：先经敏感词检查（level 2 拦截、level 1 替换），落库为 PENDING 待管理员审核。
 */
@WebServlet("/comment")
public class CommentServlet extends HttpServlet {

    private final com.gsw.dao.CommentDao commentDao = new com.gsw.dao.impl.CommentDaoImpl();
    private final com.gsw.dao.CourseDao courseDao = new com.gsw.dao.impl.CourseDaoImpl();
    private final SensitiveWordService wordService = new SensitiveWordService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        int courseId = WebUtil.intParam(req, "courseId", 0);
        String redirect = req.getContextPath() + "/course/detail?id=" + courseId;
        try {
            Course course = courseId > 0 ? courseDao.findById(courseId) : null;
            boolean canDiscuss = course != null && (course.isPubliclyVisible()
                    || "ADMIN".equals(user.getRole()) || course.getTeacherId() == user.getId());
            if (!canDiscuss) throw new IllegalArgumentException("该课程未公开，暂不能参与讨论");

            String content = req.getParameter("content");
            content = content == null ? "" : content.trim();
            if (content.isEmpty()) throw new IllegalArgumentException("评论内容不能为空");
            if (content.length() > 1000) throw new IllegalArgumentException("评论内容不能超过 1000 字");
            content = wordService.checkAndClean(content);

            Long parentId = null;
            int pid = WebUtil.intParam(req, "parentId", 0);
            if (pid > 0) parentId = (long) pid;

            commentDao.insert(user.getId(), courseId, parentId, content);
            WebUtil.flash(req, "评论已提交，管理员审核通过后将公开展示", "success");
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        }
        resp.sendRedirect(redirect);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/course");
    }
}
