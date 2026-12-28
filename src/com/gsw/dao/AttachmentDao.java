package com.gsw.dao;

import com.gsw.bean.Attachment;

public interface AttachmentDao {
    long insert(Attachment attachment);
    Attachment findById(long id);
    void bindBiz(long id, long bizId);
    void unbindBiz(long bizId, String bizType);
    void deleteById(long id);
    java.util.List<Attachment> findByBiz(long bizId, String bizType);
    long countAll();
    long sumSize();
}
