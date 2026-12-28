package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.Poem;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.CourseService;
import com.gsw.service.PoemService;
import com.gsw.service.impl.CourseServiceImpl;
import com.gsw.service.impl.PoemServiceImpl;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/course/detail")
public class CourseDetailServlet extends HttpServlet {

    private final CourseService courseService = new CourseServiceImpl();
    private final PoemService poemService = new PoemServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = WebUtil.intParam(req, "id", 0);
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        Long userId = user == null ? null : user.getId();
        Course course = id > 0 ? courseService.detail(id, userId) : null;
        if (course == null || !"PUBLISHED".equals(course.getStatus())) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            req.setAttribute("errorMsg", "未找到对应的课程");
            req.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(req, resp);
            return;
        }
        courseService.incrementView(id);
        List<Poem> poems = poemService.findByCourse(id);
        req.setAttribute("course", course);
        req.setAttribute("coursePoems", poems);
        req.setAttribute("activeNav", "course");
        req.setAttribute("pageTitle", course.getTitle() + " · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/course_detail.jsp").forward(req, resp);
    }
}
