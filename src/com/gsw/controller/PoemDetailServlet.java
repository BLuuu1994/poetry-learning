package com.gsw.controller;

import com.gsw.bean.Course;
import com.gsw.bean.LearningRecord;
import com.gsw.bean.Poem;
import com.gsw.bean.PoemLine;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.CourseService;
import com.gsw.service.PoemService;
import com.gsw.service.StudyService;
import com.gsw.service.impl.CourseServiceImpl;
import com.gsw.service.impl.PoemServiceImpl;
import com.gsw.service.impl.StudyServiceImpl;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/detail")
public class PoemDetailServlet extends HttpServlet {

    private final PoemService poemService = new PoemServiceImpl();
    private final CourseService courseService = new CourseServiceImpl();
    private final StudyService studyService = new StudyServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = WebUtil.intParam(req, "id", 0);
        Poem poem = id > 0 ? poemService.detail(id) : null;
        if (poem == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            req.setAttribute("errorMsg", "未找到对应的诗文");
            req.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(req, resp);
            return;
        }

        HttpSession currentSession = req.getSession(false);
        if (WebUtil.firstViewInSession(currentSession, "viewedPoemIds", id)) {
            poemService.incrementView(id);
            poem.setViewCount(poem.getViewCount() + 1);
        }
        List<PoemLine> lines = poemService.lines(id);
        List<String> tags = poemService.tags(id);
        List<Poem> related = poemService.related(id);
        List<Course> relatedCourses = courseService.findByPoem(id);
        List<com.gsw.bean.Note> publicNotes = new com.gsw.dao.impl.NoteDaoImpl().findApprovedByPoem(id, 20);
        req.setAttribute("publicNotes", publicNotes);

        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        boolean favorite = false;
        LearningRecord record = null;
        if (user != null) {
            favorite = studyService.isFavorite(user.getId(), "POEM", id);
            record = studyService.findPoemRecord(user.getId(), id);
            req.setAttribute("hasActivePlan", studyService.hasActivePlan(user.getId(), id));
        }
        req.setAttribute("defaultPlanDate", java.time.LocalDate.now().plusDays(3).toString());

        req.setAttribute("poem", poem);
        req.setAttribute("lines", lines);
        req.setAttribute("lineCount", lines.size());
        req.setAttribute("tags", tags);
        req.setAttribute("related", related);
        req.setAttribute("relatedCourses", relatedCourses);
        req.setAttribute("favorite", favorite);
        req.setAttribute("learningRecord", record);
        req.setAttribute("progress", record == null ? 0 : record.getProgressInt());
        req.setAttribute("activeNav", poem.getScope());
        req.setAttribute("pageTitle", poem.getTitle() + " · 诗词讲堂");
        req.setAttribute("loggedIn", user != null);
        req.getRequestDispatcher("/WEB-INF/jsp/poem_detail.jsp").forward(req, resp);
    }
}
