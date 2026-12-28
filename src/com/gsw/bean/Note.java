package com.gsw.bean;

import java.util.Date;

public class Note {
    private long id;
    private long userId;
    private String userName;
    private Integer poemId;
    private String poemTitle;
    private String quote;
    private String content;
    private int isPublic;
    private String auditStatus;
    private Date createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getAuditStatusLabel() {
        if ("APPROVED".equals(auditStatus)) return "已通过";
        if ("REJECTED".equals(auditStatus)) return "已驳回";
        return "待审核";
    }
    public Integer getPoemId() { return poemId; }
    public void setPoemId(Integer poemId) { this.poemId = poemId; }
    public String getPoemTitle() { return poemTitle; }
    public void setPoemTitle(String poemTitle) { this.poemTitle = poemTitle; }
    public String getQuote() { return quote; }
    public void setQuote(String quote) { this.quote = quote; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getIsPublic() { return isPublic; }
    public void setIsPublic(int isPublic) { this.isPublic = isPublic; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
