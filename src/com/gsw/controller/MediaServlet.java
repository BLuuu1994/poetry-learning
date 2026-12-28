package com.gsw.controller;

import com.gsw.bean.Attachment;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.AttachmentService;
import com.gsw.util.RangeUtil;
import com.gsw.util.UploadUtil;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 媒体流式服务：按附件 ID 输出文件流，支持 HTTP Range（206 Partial Content）实现视频拖动/断点续播。
 * 访问前校验课程公开状态与审核状态，草稿/待审视频仅上传者本人与管理员可见。
 */
@WebServlet("/media")
public class MediaServlet extends HttpServlet {

    private final AttachmentService attachmentService = new AttachmentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = 0;
        try { id = Long.parseLong(WebUtil.param(req, "id")); } catch (NumberFormatException ignored) {}
        Attachment att = id > 0 ? attachmentService.findById(id) : null;
        if (att == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        javax.servlet.http.HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (!attachmentService.canView(att, user)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        File file;
        try {
            file = UploadUtil.resolveSafeFile(att.getPath());
        } catch (Exception e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!file.exists() || !file.isFile()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        long size = file.length();
        String mime = att.getMime() != null ? att.getMime() : getServletContext().getMimeType(file.getName());
        if (mime == null) mime = "application/octet-stream";
        resp.setContentType(mime);
        resp.setHeader("Accept-Ranges", "bytes");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Cache-Control", "private, max-age=3600");

        long start = 0;
        long end = size - 1;
        String range = req.getHeader("Range");
        try {
            long[] parsed = RangeUtil.parse(range, size);
            if (parsed != null) {
                start = parsed[0];
                end = parsed[1];
            }
        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE); // 416
            resp.setHeader("Content-Range", "bytes */" + size);
            return;
        }

        boolean partial = start > 0 || end < size - 1;
        long contentLength = end - start + 1;
        if (partial) {
            resp.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT); // 206
            resp.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + size);
        } else {
            resp.setStatus(HttpServletResponse.SC_OK);
        }
        resp.setContentLengthLong(contentLength);
        if ("HEAD".equalsIgnoreCase(req.getMethod())) return;

        OutputStream out = resp.getOutputStream();
        long remaining = contentLength;
        try (FileInputStream fis = new FileInputStream(file)) {
            long skipped = 0;
            while (skipped < start) {
                long s = fis.skip(start - skipped);
                if (s <= 0) {
                    if (fis.read() == -1) break;
                    s = 1;
                }
                skipped += s;
            }
            BufferedInputStream in = new BufferedInputStream(fis);
            byte[] buffer = new byte[64 * 1024];
            while (remaining > 0) {
                int toRead = (int) Math.min(buffer.length, remaining);
                int n = in.read(buffer, 0, toRead);
                if (n == -1) break;
                out.write(buffer, 0, n);
                remaining -= n;
            }
            out.flush();
        } catch (IOException e) {
            // 客户端关闭播放器/拖动进度条导致的连接中断属正常情况，不转发错误页破坏流
            String msg = String.valueOf(e.getMessage());
            if (!msg.contains("Broken pipe") && !msg.contains("Connection reset") && !msg.contains("中止")) {
                getServletContext().log("Media stream ended early for attachment " + id, e);
            }
        }
    }

    @Override
    protected void doHead(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        doGet(req, resp);
    }
}
