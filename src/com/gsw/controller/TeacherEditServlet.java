package com.gsw.controller;

import com.gsw.bean.Attachment;
import com.gsw.bean.Course;
import com.gsw.bean.Poem;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.AttachmentService;
import com.gsw.service.CourseService;
import com.gsw.service.PoemService;
import com.gsw.service.impl.CourseServiceImpl;
import com.gsw.service.impl.PoemServiceImpl;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

/**
 * 教师课程新建/编辑页与保存：
 * - 支持 AJAX 预上传后携带 attachmentId 提交；
 * - 亦兼容直接 multipart 表单上传 videoFile / audioFile / coverFile（无 JS 降级路径）。
 */
@WebServlet("/teacher/edit")
@MultipartConfig(fileSizeThreshold = 2 * 1024 * 1024, maxFileSize = 80L * 1024 * 1024, maxRequestSize = 85L * 1024 * 1024)
public class TeacherEditServlet extends HttpServlet {

    private final CourseService courseService = new CourseServiceImpl();
    private final PoemService poemService = new PoemServiceImpl();
    private final AttachmentService attachmentService = new AttachmentService();

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private boolean canManage(User user) {
        return user != null && ("TEACHER".equals(user.getRole()) || "ADMIN".equals(user.getRole()));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = currentUser(req);
        if (!canManage(user)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        int id = WebUtil.intParam(req, "id", 0);
        Course course = null;
        List<Integer> selectedPoemIds = new ArrayList<>();
        List<Poem> selectedPoems = new ArrayList<>();
        if (id > 0) {
            course = courseService.detail(id, user.getId());
            if (course == null || (!"ADMIN".equals(user.getRole()) && course.getTeacherId() != user.getId())) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                req.setAttribute("forbiddenMsg", "只能编辑自己创建的课程");
                req.getRequestDispatcher("/WEB-INF/jsp/403.jsp").forward(req, resp);
                return;
            }
            selectedPoemIds = courseService.coursePoemIds(id);
            for (Integer pid : selectedPoemIds) {
                Poem p = poemService.detail(pid);
                if (p != null) selectedPoems.add(p);
            }
        }
        if (course == null) course = new Course();

        String keepIds = WebUtil.param(req, "keepIds");
        if (!keepIds.isEmpty()) {
            List<Integer> merged = new ArrayList<>();
            for (String part : keepIds.split(",")) {
                try {
                    int pid = Integer.parseInt(part.trim());
                    if (pid > 0 && !merged.contains(pid)) merged.add(pid);
                } catch (NumberFormatException ignored) {}
            }
            selectedPoemIds = merged;
            selectedPoems = new ArrayList<>();
            for (Integer pid : selectedPoemIds) {
                Poem p = poemService.detail(pid);
                if (p != null) selectedPoems.add(p);
            }
        }

        // 诗文搜索候选（用于关联诗文搜索多选）
        String poemKeyword = WebUtil.param(req, "poemKeyword");
        List<Poem> candidatePoems = poemKeyword.isEmpty()
                ? poemService.list("all", null, null, null, null, null, 12, 0)
                : poemService.list("all", null, null, null, poemKeyword, null, 20, 0);

        req.setAttribute("course", course);
        req.setAttribute("selectedPoemIds", selectedPoemIds);
        req.setAttribute("selectedPoems", selectedPoems);
        req.setAttribute("candidatePoems", candidatePoems);
        req.setAttribute("poemKeyword", poemKeyword);
        req.setAttribute("stages", Arrays.asList("小学", "初中", "高中", "成人"));
        req.setAttribute("activeNav", "teacher");
        req.setAttribute("pageTitle", (id > 0 ? "编辑课程" : "新建课程") + " · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/teacher_course_edit.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = currentUser(req);
        if (!canManage(user)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            Long videoAttId = longOrNull(req.getParameter("videoAttachmentId"));
            Long audioAttId = longOrNull(req.getParameter("audioAttachmentId"));
            Long coverAttId = longOrNull(req.getParameter("coverAttachmentId"));

            // 无 JS 兜底：若表单直接附带文件则现场上传
            Attachment directVideo = tryDirectUpload(req, user, "videoFile", "VIDEO");
            if (directVideo != null) videoAttId = directVideo.getId();
            Attachment directAudio = tryDirectUpload(req, user, "audioFile", "AUDIO");
            if (directAudio != null) audioAttId = directAudio.getId();
            Attachment directCover = tryDirectUpload(req, user, "coverFile", "COVER");
            if (directCover != null) coverAttId = directCover.getId();

            Course input = new Course();
            input.setId(WebUtil.intParam(req, "id", 0));
            input.setTitle(WebUtil.param(req, "title"));
            input.setType(WebUtil.param(req, "type"));
            input.setGradeStage(WebUtil.param(req, "gradeStage"));
            input.setTextbookEdition(WebUtil.param(req, "textbookEdition"));
            input.setDifficulty(WebUtil.param(req, "difficulty"));
            input.setSummary(WebUtil.param(req, "summary"));
            input.setHandout(req.getParameter("handout") == null ? "" : req.getParameter("handout"));
            input.setDurationSec(WebUtil.intParam(req, "durationSec", 0));
            input.setSortNo(WebUtil.intParam(req, "sortNo", 0));

            List<Integer> poemIds = parseIntList(req.getParameterValues("poemIds"));
            if (poemIds.isEmpty()) {
                String csv = WebUtil.param(req, "poemIdsCsv");
                if (!csv.isEmpty()) poemIds = parseIntList(csv.split(","));
            }
            Integer primaryPoemId = poemIds.isEmpty() ? null : poemIds.get(0);
            String submitMode = WebUtil.param(req, "submitMode");

            int courseId = courseService.saveCourse(user, input, videoAttId, audioAttId, coverAttId, poemIds, primaryPoemId, submitMode);
            WebUtil.flash(req, "publish".equals(submitMode)
                    ? "课程已保存并提交管理员审核，审核通过后将公开展示"
                    : "课程草稿已保存", "success");
            resp.sendRedirect(req.getContextPath() + "/teacher");
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, "保存失败：" + e.getMessage(), "error");
            int id = WebUtil.intParam(req, "id", 0);
            resp.sendRedirect(req.getContextPath() + "/teacher/edit" + (id > 0 ? "?id=" + id : ""));
        } catch (Exception e) {
            System.err.println("[Teacher] 保存课程异常：" + e.getMessage());
            WebUtil.flash(req, "保存失败，请稍后重试", "error");
            resp.sendRedirect(req.getContextPath() + "/teacher");
        }
    }

    private Attachment tryDirectUpload(HttpServletRequest req, User user, String field, String bizType) throws Exception {
        String ct = req.getContentType();
        if (ct == null || !ct.toLowerCase().startsWith("multipart/")) return null;
        Part part;
        try {
            part = req.getPart(field);
        } catch (IllegalStateException e) {
            throw new IllegalArgumentException("上传文件超过大小上限（视频最大 80MB）");
        }
        if (part == null || part.getSubmittedFileName() == null || part.getSubmittedFileName().isEmpty() || part.getSize() <= 0) return null;
        return attachmentService.upload(user, part.getInputStream(), part.getSize(), part.getSubmittedFileName(), part.getContentType(), bizType);
    }

    private Long longOrNull(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try { return Long.parseLong(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    private List<Integer> parseIntList(String[] values) {
        List<Integer> list = new ArrayList<>();
        if (values == null) return list;
        for (String v : values) {
            if (v == null) continue;
            for (String part : v.split(",")) {
                try {
                    int n = Integer.parseInt(part.trim());
                    if (n > 0 && !list.contains(n)) list.add(n);
                } catch (NumberFormatException ignored) {}
            }
        }
        return list;
    }
}
