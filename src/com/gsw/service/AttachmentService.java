package com.gsw.service;

import com.gsw.bean.Attachment;
import com.gsw.bean.Course;
import com.gsw.bean.User;
import com.gsw.dao.AttachmentDao;
import com.gsw.dao.CourseDao;
import com.gsw.dao.impl.AttachmentDaoImpl;
import com.gsw.dao.impl.CourseDaoImpl;
import com.gsw.util.UploadUtil;
import java.io.IOException;
import java.io.InputStream;

public class AttachmentService {

    private final AttachmentDao attachmentDao = new AttachmentDaoImpl();
    private final CourseDao courseDao = new CourseDaoImpl();

    public Attachment upload(User uploader, InputStream in, long size, String originalName, String contentType, String bizType)
            throws IOException {
        if (uploader == null) throw new IllegalArgumentException("请先登录后再上传文件");
        UploadUtil.SavedFile saved = UploadUtil.saveStream(in, size, originalName, contentType, bizType);
        Attachment att = new Attachment();
        att.setOwnerId(uploader.getId());
        att.setBizType("IMAGE".equals(bizType) ? "COVER" : bizType);
        att.setPath(saved.relativePath);
        att.setOriginalName(saved.originalName);
        att.setSizeBytes(saved.sizeBytes);
        att.setMime(saved.mime);
        try {
            attachmentDao.insert(att);
            return att;
        } catch (RuntimeException e) {
            UploadUtil.deletePhysicalQuietly(saved.relativePath);
            throw e;
        }
    }

    public Attachment findById(long id) {
        if (id <= 0) return null;
        return attachmentDao.findById(id);
    }

    public void deleteWithFile(long attachmentId) {
        Attachment att = attachmentDao.findById(attachmentId);
        if (att == null) return;
        try {
            attachmentDao.deleteById(att.getId());
        } finally {
            UploadUtil.deletePhysicalQuietly(att.getPath());
        }
    }

    /** 校验附件归属与业务类型，返回附件供课程绑定使用 */
    public Attachment requireOwnedAttachment(long attachmentId, User operator, String expectedBizType) {
        Attachment att = attachmentDao.findById(attachmentId);
        if (att == null) throw new IllegalArgumentException("所选媒体文件不存在或已被删除（ID:" + attachmentId + "）");
        if (!"ADMIN".equals(operator.getRole()) && att.getOwnerId() != operator.getId()) {
            throw new IllegalArgumentException("无权使用其他用户上传的媒体文件");
        }
        String type = expectedBizType;
        if ("COVER".equals(type) && !"COVER".equals(att.getBizType()) && !"IMAGE".equals(att.getBizType())) {
            throw new IllegalArgumentException("所选附件不是封面图片");
        }
        if ("VIDEO".equals(type) && !"VIDEO".equals(att.getBizType())) {
            throw new IllegalArgumentException("所选附件不是课程视频");
        }
        if ("AUDIO".equals(type) && !"AUDIO".equals(att.getBizType())) {
            throw new IllegalArgumentException("所选附件不是课程音频");
        }
        return att;
    }

    /**
     * 媒体访问权限：
     * - 上传者本人或 ADMIN 始终可预览（用于审核预览与草稿预览）；
     * - 已绑定到公开课程的媒体公开可访问；
     * - 未公开或未审核课程绑定的媒体，其他人不可访问。
     */
    public boolean canView(Attachment att, User viewer) {
        if (att == null) return false;
        if (viewer != null && (viewer.getId() == att.getOwnerId() || "ADMIN".equals(viewer.getRole()))) return true;
        if ("AVATAR".equals(att.getBizType())) return true; // 用户头像公开可见（上传时已做图片白名单与魔数校验）
        Long bizId = att.getBizId();
        if (bizId == null) return false; // 尚未绑定课程的孤儿附件仅上传者与管理员可见
        String bt = att.getBizType();
        if ("VIDEO".equals(bt) || "AUDIO".equals(bt) || "COVER".equals(bt) || "IMAGE".equals(bt)) {
            Course course = courseDao.findById(bizId.intValue());
            return course != null && course.isPubliclyVisible();
        }
        return false;
    }
}
