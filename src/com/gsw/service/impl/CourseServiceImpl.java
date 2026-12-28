package com.gsw.service.impl;

import com.gsw.bean.Attachment;
import com.gsw.bean.Course;
import com.gsw.bean.PageBean;
import com.gsw.bean.User;
import com.gsw.dao.AttachmentDao;
import com.gsw.dao.CourseDao;
import com.gsw.dao.LearningDao;
import com.gsw.dao.PoemDao;
import com.gsw.dao.impl.AttachmentDaoImpl;
import com.gsw.dao.impl.CourseDaoImpl;
import com.gsw.dao.impl.LearningDaoImpl;
import com.gsw.dao.impl.PoemDaoImpl;
import com.gsw.service.AttachmentService;
import com.gsw.service.CourseService;
import com.gsw.service.SensitiveWordService;
import com.gsw.util.UploadUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CourseServiceImpl implements CourseService {

    private final CourseDao courseDao = new CourseDaoImpl();
    private final LearningDao learningDao = new LearningDaoImpl();
    private final AttachmentDao attachmentDao = new AttachmentDaoImpl();
    private final PoemDao poemDao = new PoemDaoImpl();
    private final SensitiveWordService wordService = new SensitiveWordService();
    private final AttachmentService attachmentService = new AttachmentService();

    private void fillProgress(List<Course> courses, Long userId) {
        if (userId == null || courses == null || courses.isEmpty()) return;
        Map<Integer, Integer> map = learningDao.findProgressMap(userId, "COURSE");
        for (Course c : courses) {
            c.setProgress(map.getOrDefault(c.getId(), 0));
        }
    }

    @Override
    public List<Course> listPublished(String stage, Long userId) {
        return listPublished(stage, null, userId);
    }

    @Override
    public List<Course> listPublished(String stage, String type, Long userId) {
        List<Course> list = courseDao.findPublished(stage, type);
        fillProgress(list, userId);
        return list;
    }

    @Override
    public Course detail(int id, Long userId) {
        Course c = courseDao.findById(id);
        if (c != null && userId != null) {
            c.setProgress(learningDao.findProgressMap(userId, "COURSE").getOrDefault(id, 0));
        }
        return c;
    }

    @Override
    public List<Course> findByPoem(int poemId) {
        return courseDao.findByPoem(poemId);
    }

    @Override
    public List<Course> findByTeacher(long teacherId, Long viewerId) {
        List<Course> list = courseDao.findByTeacher(teacherId);
        fillProgress(list, viewerId);
        return list;
    }

    @Override
    public List<Course> findAll(Long viewerId) {
        List<Course> list = courseDao.findAll();
        fillProgress(list, viewerId);
        return list;
    }

    @Override
    public void incrementView(int id) { courseDao.incrementView(id); }

    @Override
    public void updateStatus(int id, String status) { courseDao.updateStatus(id, status); }

    private boolean canOperate(User operator, Course course) {
        if (operator == null || course == null) return false;
        return "ADMIN".equals(operator.getRole()) || course.getTeacherId() == operator.getId();
    }

    @Override
    public int saveCourse(User operator, Course input, Long videoAttachmentId, Long audioAttachmentId, Long coverAttachmentId,
                          List<Integer> poemIds, Integer primaryPoemId, String submitMode) {
        if (operator == null || !("TEACHER".equals(operator.getRole()) || "ADMIN".equals(operator.getRole()))) {
            throw new IllegalArgumentException("仅教师或管理员可维护课程");
        }
        if (input.getTitle() == null || input.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("课程标题不能为空");
        }
        if (input.getTitle().trim().length() > 120) throw new IllegalArgumentException("课程标题不能超过 120 字");
        if (!("VIDEO".equals(input.getType()) || "AUDIO".equals(input.getType()) || "TEXT".equals(input.getType()))) {
            throw new IllegalArgumentException("课程形式必须是 VIDEO / AUDIO / TEXT");
        }
        if (input.getSummary() != null && input.getSummary().length() > 500) throw new IllegalArgumentException("课程简介不能超过 500 字");
        if (input.getGradeStage() != null && !input.getGradeStage().isEmpty()
                && !("小学".equals(input.getGradeStage()) || "初中".equals(input.getGradeStage())
                    || "高中".equals(input.getGradeStage()) || "成人".equals(input.getGradeStage()))) {
            throw new IllegalArgumentException("非法的适用学段");
        }

        Course existing = input.getId() > 0 ? courseDao.findById(input.getId()) : null;
        if (input.getId() > 0 && existing == null) throw new IllegalArgumentException("要编辑的课程不存在");
        if (existing != null && !canOperate(operator, existing)) throw new IllegalArgumentException("只能修改自己创建的课程");

        // 敏感词过滤（level 2 拦截，level 1 替换为＊）
        String title = wordService.checkAndClean(input.getTitle().trim());
        String summary = input.getSummary() == null ? "" : wordService.checkAndClean(input.getSummary().trim());
        String handout = input.getHandout() == null ? "" : wordService.checkAndClean(input.getHandout());

        Course target = existing != null ? existing : new Course();
        target.setTitle(title);
        target.setType(input.getType());
        target.setTeacherId(existing != null ? existing.getTeacherId() : operator.getId());
        target.setGradeStage(emptyToNull(input.getGradeStage()));
        target.setTextbookEdition(emptyToNull(input.getTextbookEdition()));
        target.setDifficulty(emptyToNull(input.getDifficulty()));
        target.setSummary(summary);
        target.setHandout(handout);
        target.setDurationSec(Math.max(0, input.getDurationSec()));
        target.setSortNo(input.getSortNo());

        // 媒体附件绑定：优先使用本次新上传的附件；未传新附件时保留原有媒体路径
        String oldVideo = target.getVideoPath();
        String oldAudio = target.getAudioPath();
        String oldCover = target.getCoverPath();

        Attachment videoAtt = null, audioAtt = null, coverAtt = null;
        if (videoAttachmentId != null && videoAttachmentId > 0) {
            videoAtt = attachmentService.requireOwnedAttachment(videoAttachmentId, operator, "VIDEO");
            target.setVideoPath(UploadUtil.toMediaUrl(videoAtt.getId()));
        } else if (existing != null && oldVideo != null && !oldVideo.startsWith("/media?id=") && !oldVideo.isEmpty()) {
            // 历史遗留的外链路径不再作为已上传视频使用，清空由教师重新上传
            target.setVideoPath(null);
        } else {
            target.setVideoPath(oldVideo);
        }

        if (audioAttachmentId != null && audioAttachmentId > 0) {
            audioAtt = attachmentService.requireOwnedAttachment(audioAttachmentId, operator, "AUDIO");
            target.setAudioPath(UploadUtil.toMediaUrl(audioAtt.getId()));
        } else {
            target.setAudioPath(oldAudio);
        }

        if (coverAttachmentId != null && coverAttachmentId > 0) {
            coverAtt = attachmentService.requireOwnedAttachment(coverAttachmentId, operator, "COVER");
            target.setCoverPath(UploadUtil.toMediaUrl(coverAtt.getId()));
        } else {
            target.setCoverPath(oldCover);
        }

        boolean publish = "publish".equals(submitMode);
        if (publish) {
            // 提交审核前完整性校验：视频课必须有已上传视频，音频课必须有音频，图文课必须有讲义
            if ("VIDEO".equals(target.getType()) && (target.getVideoPath() == null || target.getVideoPath().isEmpty())) {
                throw new IllegalArgumentException("视频课程发布审核前请先上传课程视频");
            }
            if ("AUDIO".equals(target.getType()) && (target.getAudioPath() == null || target.getAudioPath().isEmpty())) {
                throw new IllegalArgumentException("音频课程发布审核前请先上传课程音频");
            }
            if ("TEXT".equals(target.getType()) && handout.trim().isEmpty()) {
                throw new IllegalArgumentException("图文课程发布审核前请填写课程讲义正文");
            }
            target.setStatus("PUBLISHED");
            // 每次提交发布都进入待审核状态，管理员审核通过后才对公众开放
            target.setAuditStatus("PENDING");
            target.setAuditRemark(null);
        } else {
            target.setStatus("DRAFT");
            if (target.getAuditStatus() == null || "REJECTED".equals(target.getAuditStatus())) {
                // 草稿仅保存时若曾被驳回，保留驳回原因供教师对照修改
            }
            if (target.getAuditStatus() == null) target.setAuditStatus("PENDING");
        }

        // 冗余检索列：标题 + 简介 + 关联诗文标题
        StringBuilder search = new StringBuilder(title).append(' ').append(summary);
        if (poemIds != null) {
            for (Integer pid : poemIds) {
                if (pid == null || pid <= 0) continue;
                com.gsw.bean.Poem p = poemDao.findAnyById(pid);
                if (p != null) search.append(' ').append(p.getTitle());
            }
        }
        String st = search.toString();
        target.setSearchText(st.length() > 500 ? st.substring(0, 500) : st);

        int courseId;
        if (existing == null) {
            courseId = courseDao.insert(target);
            if (courseId <= 0) throw new IllegalArgumentException("课程保存失败");
        } else {
            target.setId(existing.getId());
            courseId = existing.getId();
            courseDao.update(target);
        }

        // 绑定新附件到课程（防越权挂接他人附件）并清理被替换的旧附件
        Set<Long> keepIds = new HashSet<>();
        if (videoAtt != null) { attachmentDao.bindBiz(videoAtt.getId(), courseId); keepIds.add(videoAtt.getId()); }
        if (audioAtt != null) { attachmentDao.bindBiz(audioAtt.getId(), courseId); keepIds.add(audioAtt.getId()); }
        if (coverAtt != null) { attachmentDao.bindBiz(coverAtt.getId(), courseId); keepIds.add(coverAtt.getId()); }
        cleanupReplacedAttachments(courseId, target, keepIds);

        // 关联诗文（去重、最多 20 篇）
        List<Integer> cleanPoems = new ArrayList<>();
        if (poemIds != null) {
            for (Integer pid : poemIds) {
                if (pid != null && pid > 0 && !cleanPoems.contains(pid) && cleanPoems.size() < 20) cleanPoems.add(pid);
            }
        }
        Integer primary = primaryPoemId;
        if ((primary == null || primary <= 0) && !cleanPoems.isEmpty()) primary = cleanPoems.get(0);
        if (primary != null && !cleanPoems.contains(primary)) cleanPoems.add(0, primary);
        courseDao.replaceCoursePoems(courseId, cleanPoems, primary);
        return courseId;
    }

    private void cleanupReplacedAttachments(int courseId, Course c, Set<Long> keepIds) {
        Set<Long> referencedIds = new HashSet<>(keepIds);
        for (String p : new String[]{c.getVideoPath(), c.getAudioPath(), c.getCoverPath()}) {
            Long id = extractAttachmentId(p);
            if (id != null) referencedIds.add(id);
        }
        // 删除原先绑定到本课程、但本次已不再引用的旧媒体附件（同时清理物理文件）
        for (String bt : new String[]{"VIDEO", "AUDIO", "COVER"}) {
            for (Attachment att : attachmentDao.findByBiz(courseId, bt)) {
                if (!referencedIds.contains(att.getId())) {
                    attachmentService.deleteWithFile(att.getId());
                }
            }
        }
    }

    public static Long extractAttachmentId(String mediaUrl) {
        if (mediaUrl == null || !mediaUrl.startsWith("/media?id=")) return null;
        try {
            return Long.parseLong(mediaUrl.substring("/media?id=".length()).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public void changeStatusByTeacher(User operator, int courseId, String action, String targetStatus) {
        Course c = courseDao.findById(courseId);
        if (!canOperate(operator, c)) throw new IllegalArgumentException("无权操作该课程");
        if ("OFFLINE".equals(targetStatus)) {
            courseDao.updateStatus(courseId, "OFFLINE");
        } else if ("DRAFT".equals(targetStatus)) {
            courseDao.updateStatus(courseId, "DRAFT");
        } else if ("PUBLISHED".equals(targetStatus)) {
            if ("VIDEO".equals(c.getType()) && (c.getVideoPath() == null || c.getVideoPath().isEmpty())) {
                throw new IllegalArgumentException("该视频课程尚未上传视频，请先编辑上传");
            }
            courseDao.submitForReview(courseId);
        } else {
            throw new IllegalArgumentException("非法的课程状态");
        }
    }

    @Override
    public void deleteCourseByTeacher(User operator, int courseId, String confirmTitle) {
        Course c = courseDao.findById(courseId);
        if (!canOperate(operator, c)) throw new IllegalArgumentException("无权删除该课程");
        if (!c.getTitle().equals(confirmTitle == null ? "" : confirmTitle.trim())) {
            throw new IllegalArgumentException("确认名称与课程标题不一致，已取消删除");
        }
        if ("PUBLISHED".equals(c.getStatus()) && !"ADMIN".equals(operator.getRole())) {
            throw new IllegalArgumentException("已公开课程请先下架后再删除");
        }
        doDelete(c);
    }

    @Override
    public void reviewCourse(User admin, int courseId, boolean approve, String remark) {
        if (admin == null || !"ADMIN".equals(admin.getRole())) throw new IllegalArgumentException("仅管理员可执行审核");
        Course c = courseDao.findById(courseId);
        if (c == null) throw new IllegalArgumentException("课程不存在");
        if (approve) {
            courseDao.updateAudit(courseId, "APPROVED", (remark == null || remark.trim().isEmpty()) ? "审核通过，准予上线" : remark.trim(), admin.getId(), "PUBLISHED");
        } else {
            if (remark == null || remark.trim().isEmpty()) throw new IllegalArgumentException("驳回课程时必须填写驳回原因，便于教师修改");
            courseDao.updateAudit(courseId, "REJECTED", remark.trim(), admin.getId(), "DRAFT");
        }
    }

    @Override
    public void offlineByAdmin(User admin, int courseId, String reason) {
        if (admin == null || !"ADMIN".equals(admin.getRole())) throw new IllegalArgumentException("仅管理员可下架");
        Course c = courseDao.findById(courseId);
        if (c == null) throw new IllegalArgumentException("课程不存在");
        courseDao.updateAudit(courseId, "APPROVED",
                (reason == null || reason.trim().isEmpty() ? "管理员下架" : "管理员下架：" + reason.trim()), admin.getId(), "OFFLINE");
    }

    @Override
    public void deleteByAdmin(User admin, int courseId) {
        if (admin == null || !"ADMIN".equals(admin.getRole())) throw new IllegalArgumentException("仅管理员可删除");
        Course c = courseDao.findById(courseId);
        if (c == null) return;
        doDelete(c);
    }

    private void doDelete(Course c) {
        // deleteCascade 会在事务内删除 attachment 表记录，必须先取出物理路径再清盘
        Set<String> pathsToRemove = new HashSet<>();
        for (String bizType : new String[]{"VIDEO", "AUDIO", "COVER", "IMAGE"}) {
            List<Attachment> list = attachmentDao.findByBiz(c.getId(), bizType);
            if (list == null) continue;
            for (Attachment a : list) {
                if (a != null && a.getPath() != null) pathsToRemove.add(a.getPath());
            }
        }
        courseDao.deleteCascade(c.getId());
        for (String path : pathsToRemove) {
            UploadUtil.deletePhysicalQuietly(path);
        }
        // 兜底清理仍残留在表中的绑定附件（若 biz_type 不在上方枚举内）
        for (Attachment a : attachmentDao.findByBiz(c.getId(), "FILE")) {
            attachmentService.deleteWithFile(a.getId());
        }
    }

    @Override
    public PageBean<Course> adminPage(String status, String auditStatus, String type, String keyword, int page, int pageSize) {
        long total = courseDao.countForAdmin(status, auditStatus, type, keyword);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        List<Course> list = courseDao.findForAdmin(status, auditStatus, type, keyword, size, (cur - 1) * size);
        return new PageBean<>(list, total, cur, size);
    }

    @Override
    public List<Integer> coursePoemIds(int courseId) {
        return courseDao.findCoursePoemIds(courseId);
    }

    private String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
