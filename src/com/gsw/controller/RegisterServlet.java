package com.gsw.controller;

import com.gsw.bean.Attachment;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.dao.UserDao;
import com.gsw.dao.impl.UserDaoImpl;
import com.gsw.service.AttachmentService;
import com.gsw.service.UserService;
import com.gsw.service.impl.UserServiceImpl;
import com.gsw.util.UploadUtil;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

@WebServlet("/register")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 6L * 1024 * 1024, maxRequestSize = 8L * 1024 * 1024)
public class RegisterServlet extends HttpServlet {

    private final UserService userService = new UserServiceImpl();
    private final AttachmentService attachmentService = new AttachmentService();
    private final UserDao userDao = new UserDaoImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pageTitle", "注册 · 诗词讲堂");
        req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Content-Length 预检：超大请求在 multipart 解析前直接拒绝
        if (req.getContentLengthLong() > 8L * 1024 * 1024) {
            forwardError(req, resp, "上传内容超过大小限制（头像最大 5MB）");
            return;
        }
        try {
            doRegister(req, resp);
        } catch (IllegalStateException e) {
            // 容器级 multipart 超限异常
            forwardError(req, resp, "上传内容超过大小限制（头像最大 5MB）");
        }
    }

    private void doRegister(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = WebUtil.param(req, "username");
        String password = req.getParameter("password");
        String confirm = req.getParameter("confirmPassword");
        String nickname = WebUtil.param(req, "nickname");
        String stage = WebUtil.param(req, "stage");
        String email = WebUtil.param(req, "email");
        String textbookEdition = WebUtil.param(req, "textbookEdition");
        String studyGoal = req.getParameter("studyGoal") == null ? null : req.getParameter("studyGoal").trim();
        String agreeRaw = req.getParameter("agree");
        boolean agreed = "1".equals(agreeRaw) || "on".equalsIgnoreCase(agreeRaw) || "true".equalsIgnoreCase(agreeRaw);

        try {
            // 1. 先读取并预校验头像字节（大小+扩展名+MIME+魔数），通过后才创建账号，避免半截账号
            byte[] avatarBytes = null;
            String avatarName = null;
            String avatarMime = null;
            Part avatarPart = isMultipart(req) ? req.getPart("avatarFile") : null;
            if (avatarPart != null && avatarPart.getSize() > 0) {
                UploadUtil.Rule rule = UploadUtil.ruleFor("AVATAR");
                String submittedName = avatarPart.getSubmittedFileName();
                avatarMime = avatarPart.getContentType();
                UploadUtil.validateMeta("AVATAR", submittedName, avatarMime, avatarPart.getSize());
                avatarBytes = readLimited(avatarPart.getInputStream(), (int) rule.maxBytes);
                if (avatarBytes.length == 0 || avatarBytes.length > rule.maxBytes) {
                    throw new IllegalArgumentException("头像大小超过上限（最大 " + rule.maxSizeText() + "）");
                }
                String ext = UploadUtil.extractExt(submittedName);
                byte[] head = new byte[Math.min(32, avatarBytes.length)];
                System.arraycopy(avatarBytes, 0, head, 0, head.length);
                if (!UploadUtil.matchMagic(head, head.length, ext)) {
                    throw new IllegalArgumentException("头像文件内容与图片格式不符，请上传真实的 JPG/PNG/WEBP/GIF 图片");
                }
                avatarName = submittedName;
            }

            // 2. 服务端校验与敏感词清洗、建号（身份强制 STUDENT）
            long userId = userService.register(username, password, confirm, nickname, stage, email,
                    textbookEdition, studyGoal, agreed);

            // 3. 保存头像附件并绑定到 sys_user.avatar_path
            if (avatarBytes != null) {
                try {
                    User uploader = new User();
                    uploader.setId(userId);
                    uploader.setRole("STUDENT");
                    Attachment att = attachmentService.upload(uploader, new ByteArrayInputStream(avatarBytes),
                            avatarBytes.length, avatarName, avatarMime, "AVATAR");
                    attachmentDaoBind(att.getId(), userId);
                    userDao.updateAvatar(userId, UploadUtil.toMediaUrl(att.getId()));
                } catch (Exception avatarErr) {
                    // 文本校验与头像魔数均已通过，走到这里属于磁盘/IO 异常；账号已可用，明确告知而非误报注册失败
                    WebUtil.flash(req, "账号已注册成功，但头像保存未成功，可联系管理员补充设置", "error");
                    resp.sendRedirect(req.getContextPath() + "/login");
                    return;
                }
            }

            WebUtil.flash(req, "注册成功，请使用新账号登录", "success");
            resp.sendRedirect(req.getContextPath() + "/login");
        } catch (IllegalArgumentException e) {
            forwardError(req, resp, e.getMessage());
        }
    }

    private void attachmentDaoBind(long attachmentId, long userId) {
        new com.gsw.dao.impl.AttachmentDaoImpl().bindBiz(attachmentId, userId);
    }

    private boolean isMultipart(HttpServletRequest req) {
        String ct = req.getContentType();
        return ct != null && ct.toLowerCase(java.util.Locale.ROOT).startsWith("multipart/");
    }

    private byte[] readLimited(InputStream in, int maxBytes) throws IOException {
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > maxBytes) {
                    throw new IllegalArgumentException("头像大小超过上限（最大 5MB）");
                }
            }
            return out.toByteArray();
        }
    }

    private void backfill(HttpServletRequest req, String msg) {
        req.setAttribute("error", msg);
        req.setAttribute("username", WebUtil.param(req, "username"));
        req.setAttribute("nickname", WebUtil.param(req, "nickname"));
        req.setAttribute("stage", WebUtil.param(req, "stage"));
        req.setAttribute("email", WebUtil.param(req, "email"));
        req.setAttribute("textbookEdition", WebUtil.param(req, "textbookEdition"));
        req.setAttribute("studyGoal", req.getParameter("studyGoal"));
        req.setAttribute("agree", req.getParameter("agree"));
        req.setAttribute("pageTitle", "注册 · 诗词讲堂");
    }

    private void forwardError(HttpServletRequest req, HttpServletResponse resp, String msg) throws ServletException, IOException {
        backfill(req, msg);
        req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
    }
}
