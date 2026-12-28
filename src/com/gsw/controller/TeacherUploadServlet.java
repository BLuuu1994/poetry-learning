package com.gsw.controller;

import com.google.gson.Gson;
import com.gsw.bean.Attachment;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.AttachmentService;
import com.gsw.util.UploadUtil;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

/**
 * 教师媒体上传接口（AJAX / 表单双用，multipart/form-data）。
 * 入参：bizType=VIDEO/AUDIO/COVER（放 URL query），file 字段为文件内容。
 * 出参 JSON：{ok, attachmentId, url, name, sizeText, sizeBytes, message}
 */
@WebServlet("/teacher/upload")
@MultipartConfig(fileSizeThreshold = 2 * 1024 * 1024, maxFileSize = 80L * 1024 * 1024, maxRequestSize = 85L * 1024 * 1024)
public class TeacherUploadServlet extends HttpServlet {

    private final AttachmentService attachmentService = new AttachmentService();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null || !("TEACHER".equals(user.getRole()) || "ADMIN".equals(user.getRole()))) {
            writeJson(resp, HttpServletResponse.SC_FORBIDDEN, fail("上传课程媒体仅对教师与管理员开放"));
            return;
        }
        String bizType = WebUtil.param(req, "bizType");
        if (bizType.isEmpty()) bizType = "VIDEO";
        if (!("VIDEO".equals(bizType) || "AUDIO".equals(bizType) || "COVER".equals(bizType) || "IMAGE".equals(bizType))) {
            writeJson(resp, 400, fail("不支持的媒体类型：" + bizType));
            return;
        }
        UploadUtil.Rule rule = UploadUtil.ruleFor(bizType);

        // 1. Content-Length 预检：在解析 multipart 之前拦截超大请求，不写入任何临时文件
        long contentLength = req.getContentLengthLong();
        if (contentLength > rule.maxBytes + 2L * 1024 * 1024) {
            writeJson(resp, 413, fail(rule.label + "大小超过上限（最大 " + rule.maxSizeText() + "），请压缩后重新上传（请求体约 "
                    + String.format("%.1fMB", contentLength / (double) UploadUtil.MB) + "）"));
            return;
        }

        try {
            Part part = req.getPart("file");
            if (part == null || part.getSubmittedFileName() == null || part.getSubmittedFileName().trim().isEmpty()) {
                writeJson(resp, 400, fail("请选择要上传的" + rule.label + "文件"));
                return;
            }
            long partSize = part.getSize();
            if (partSize > rule.maxBytes) {
                writeJson(resp, 413, fail(rule.label + "大小超过上限（最大 " + rule.maxSizeText() + "），当前为 "
                        + String.format("%.1fMB", partSize / (double) UploadUtil.MB) + "，请压缩后重新上传"));
                return;
            }
            Attachment att = attachmentService.upload(user, part.getInputStream(), partSize,
                    part.getSubmittedFileName(), part.getContentType(), bizType);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("attachmentId", att.getId());
            body.put("url", UploadUtil.toMediaUrl(att.getId()));
            body.put("name", att.getOriginalName());
            body.put("sizeText", att.getSizeText());
            body.put("sizeBytes", att.getSizeBytes());
            body.put("message", "上传成功，保存课程后生效");
            writeJson(resp, 200, body);
        } catch (IllegalStateException e) {
            // Servlet 容器 maxFileSize / maxRequestSize 拒绝
            writeJson(resp, 413, fail("上传文件超过大小限制（" + rule.label + "最大 " + rule.maxSizeText() + "），请压缩文件后重试"));
        } catch (IllegalArgumentException e) {
            writeJson(resp, 400, fail(e.getMessage()));
        } catch (Exception e) {
            System.err.println("[Upload] 上传失败：" + e.getMessage());
            writeJson(resp, 500, fail("文件保存失败：" + (e.getMessage() == null ? "服务器处理异常" : e.getMessage())));
        }
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("message", msg == null ? "上传失败" : msg);
        return m;
    }

    private void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(gson.toJson(body));
    }
}
