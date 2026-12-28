package com.gsw.service;

import com.gsw.bean.CourseComment;
import com.gsw.bean.Note;
import com.gsw.bean.OperationLog;
import com.gsw.bean.PageBean;
import com.gsw.bean.Poem;
import com.gsw.bean.SensitiveWord;
import com.gsw.bean.Tag;
import com.gsw.bean.User;
import com.gsw.dao.CommentDao;
import com.gsw.dao.CourseDao;
import com.gsw.dao.NoteDao;
import com.gsw.dao.OperationLogDao;
import com.gsw.dao.PoemDao;
import com.gsw.dao.TagDao;
import com.gsw.dao.UserDao;
import com.gsw.dao.UserTokenDao;
import com.gsw.dao.impl.CommentDaoImpl;
import com.gsw.dao.impl.CourseDaoImpl;
import com.gsw.dao.impl.NoteDaoImpl;
import com.gsw.dao.impl.OperationLogDaoImpl;
import com.gsw.dao.impl.PoemDaoImpl;
import com.gsw.dao.impl.TagDaoImpl;
import com.gsw.dao.impl.UserDaoImpl;
import com.gsw.dao.impl.UserTokenDaoImpl;
import java.util.List;
import java.util.stream.Collectors;

public class AdminService {

    private final CourseDao courseDao = new CourseDaoImpl();
    private final CommentDao commentDao = new CommentDaoImpl();
    private final NoteDao noteDao = new NoteDaoImpl();
    private final UserDao userDao = new UserDaoImpl();
    private final UserTokenDao userTokenDao = new UserTokenDaoImpl();
    private final PoemDao poemDao = new PoemDaoImpl();
    private final TagDao tagDao = new TagDaoImpl();
    private final OperationLogDao logDao = new OperationLogDaoImpl();
    private final SensitiveWordService wordService = new SensitiveWordService();
    private final com.gsw.dao.AttachmentDao attachmentDao = new com.gsw.dao.impl.AttachmentDaoImpl();

    public long[] countCards() {
        // [课程总数, 待审课程, 已公开课程, 待审评论, 待审公开笔记, 正常用户, 禁用用户, 附件数]
        return new long[]{
            courseDao.countForAdmin(null, null, null, null),
            courseDao.countByAuditStatus("PENDING"),
            courseDao.countForAdmin("PUBLISHED", "APPROVED", null, null),
            commentDao.countByAudit("PENDING"),
            noteDao.countByAudit("PENDING"),
            userDao.countByStatus(1),
            userDao.countByStatus(0),
            attachmentDao.countAll()
        };
    }

    public long attachmentTotalBytes() { return attachmentDao.sumSize(); }

    public long poemTotalCount() { return poemDao.countByStatus(1) + poemDao.countByStatus(0); }

    public List<OperationLog> recentLogs(int limit) {
        return logDao.find(null, null, limit, 0);
    }

    public void log(Long userId, String action, String target, String ip) {
        logDao.insert(userId, action, target, ip);
    }

    // ---------------- 诗文管理 ----------------

    public PageBean<Poem> poemPage(String keyword, Integer status, int page, int pageSize) {
        long total = poemDao.countForAdmin(keyword, status);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        return new PageBean<>(poemDao.findForAdmin(keyword, status, size, (cur - 1) * size), total, cur, size);
    }

    public Poem poemForAdmin(int id) {
        return poemDao.findAnyById(id);
    }

    public void updatePoem(User admin, int id, String title, String famousLine, String translation, String appreciation, String background) {
        Poem p = poemDao.findAnyById(id);
        if (p == null) throw new IllegalArgumentException("诗文不存在");
        if (title == null || title.trim().isEmpty()) throw new IllegalArgumentException("篇名不能为空");
        String cleanTitle = wordService.checkAndClean(title.trim());
        String cleanFamous = famousLine == null ? "" : wordService.checkAndClean(famousLine.trim());
        String cleanTrans = translation == null ? "" : wordService.checkAndClean(translation.trim());
        String cleanApp = appreciation == null ? "" : wordService.checkAndClean(appreciation.trim());
        String cleanBg = background == null ? "" : wordService.checkAndClean(background.trim());

        // 维护 search_text：篇名 + 作者 + 名句 + 首句 + 标签
        List<String> tags = poemDao.findTags(id);
        String firstLine = p.getContent() == null ? "" : p.getContent().split("\\n")[0].replaceAll("[，。！？、]", "");
        StringBuilder sb = new StringBuilder(cleanTitle).append(' ').append(p.getAuthorName() == null ? "" : p.getAuthorName());
        if (!cleanFamous.isEmpty()) sb.append(' ').append(cleanFamous);
        if (!firstLine.isEmpty()) sb.append(' ').append(firstLine);
        for (String tag : tags) sb.append(' ').append(tag);
        String searchText = sb.toString().trim();
        if (searchText.length() > 500) searchText = searchText.substring(0, 500);
        poemDao.updateAdminContent(id, cleanTitle, cleanFamous, emptyToNull(cleanTrans), emptyToNull(cleanApp), emptyToNull(cleanBg), searchText);
    }

    public void setPoemStatus(User admin, int id, int status) {
        Poem p = poemDao.findAnyById(id);
        if (p == null) throw new IllegalArgumentException("诗文不存在");
        poemDao.updateStatus(id, status == 1 ? 1 : 0);
    }

    // ---------------- 评论与笔记审核 ----------------

    public PageBean<CourseComment> commentPage(String auditStatus, String keyword, int page, int pageSize) {
        long total = commentDao.countForAdmin(auditStatus, keyword);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        return new PageBean<>(commentDao.findForAdmin(auditStatus, keyword, size, (cur - 1) * size), total, cur, size);
    }

    public void auditComment(long id, boolean approve) {
        commentDao.updateAudit(id, approve ? "APPROVED" : "REJECTED");
    }

    public void deleteComment(long id) {
        commentDao.delete(id);
    }

    public PageBean<Note> notePage(String auditStatus, int page, int pageSize) {
        long total = noteDao.countForAdmin(auditStatus);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        return new PageBean<>(noteDao.findForAdmin(auditStatus, size, (cur - 1) * size), total, cur, size);
    }

    public void auditNote(long id, boolean approve) {
        noteDao.updateAudit(id, approve ? "APPROVED" : "REJECTED");
    }

    public void deleteNote(long id) {
        noteDao.delete(id);
    }

    // ---------------- 用户管理 ----------------

    public PageBean<User> userPage(String role, Integer status, String keyword, int page, int pageSize) {
        long total = userDao.countForAdmin(role, status, keyword);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        return new PageBean<>(userDao.findForAdmin(role, status, keyword, size, (cur - 1) * size), total, cur, size);
    }

    public void setUserStatus(User operator, long userId, boolean enable) {
        if (operator == null || !"ADMIN".equals(operator.getRole())) throw new IllegalArgumentException("仅管理员可操作");
        if (!enable && userId == operator.getId()) throw new IllegalArgumentException("不能禁用当前登录的管理员账号");
        if (!enable && userId == 1) throw new IllegalArgumentException("系统主管理员账号（ID=1）受保护，不能禁用");
        User target = userDao.findById(userId);
        if (target == null) throw new IllegalArgumentException("用户不存在");
        userDao.updateStatus(userId, enable ? 1 : 0);
        if (!enable) {
            userTokenDao.deleteByUserId(userId); // 立即吊销全部登录令牌
        }
    }

    // ---------------- 标签与敏感词 ----------------

    public PageBean<Tag> tagPage(String category, int page, int pageSize) {
        long total = tagDao.count(category);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        return new PageBean<>(tagDao.findAll(category, size, (cur - 1) * size), total, cur, size);
    }

    public List<Tag> allEnabledTags() { return tagDao.findEnabled(); }

    public void addTag(String name, String category) {
        if (name == null || name.trim().isEmpty() || name.trim().length() > 30) throw new IllegalArgumentException("标签名需为 1-30 字");
        if (!("THEME".equals(category) || "EXAM".equals(category) || "COURSE".equals(category))) {
            throw new IllegalArgumentException("非法的标签分类");
        }
        tagDao.insert(name.trim(), category);
    }

    public void mergeTag(int sourceId, int targetId) { tagDao.merge(sourceId, targetId); }

    public void setTagStatus(int id, int status) { tagDao.updateStatus(id, status == 1 ? 1 : 0); }

    public List<SensitiveWord> sensitiveWords() { return wordService.listAll(); }

    public void addSensitiveWord(String word, int level) { wordService.addWord(word, level); }

    public void removeSensitiveWord(long id) { wordService.removeWord(id); }

    // ---------------- 日志分页 ----------------

    public PageBean<OperationLog> logPage(String action, String keyword, int page, int pageSize) {
        long total = logDao.count(action, keyword);
        int size = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        int cur = Math.min(Math.max(1, page), totalPages);
        List<OperationLog> list = logDao.find(action, keyword, size, (cur - 1) * size);
        return new PageBean<>(list, total, cur, size);
    }

    private String emptyToNull(String s) { return s == null || s.trim().isEmpty() ? null : s.trim(); }

    public List<String> idsToString(List<Integer> ids) {
        return ids == null ? java.util.Collections.emptyList() : ids.stream().map(String::valueOf).collect(Collectors.toList());
    }
}
