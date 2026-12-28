package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.CourseService;
import com.gsw.service.impl.CourseServiceImpl;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/course")
public class CourseListServlet extends HttpServlet {

    private final CourseService courseService = new CourseServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String stage = WebUtil.param(req, "stage");
        String type = WebUtil.param(req, "type");
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        Long userId = user == null ? null : user.getId();
        List<Course> courses = courseService.listPublished(stage, type, userId);
        req.setAttribute("courses", courses);
        req.setAttribute("stages", Arrays.asList("小学", "初中", "高中"));
        req.setAttribute("selectedStage", stage);
        req.setAttribute("selectedType", type);
        req.setAttribute("activeNav", "course");
        req.setAttribute("pageTitle", "课程中心 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/course_list.jsp").forward(req, resp);
    }
}
