package com.gsw.bean;

public class Course {
    private int id;
    private String title;
    private String type;
    private long teacherId;
    private String teacherName;
    private String gradeStage;
    private String difficulty;
    private String summary;
    private String coverPath;
    private String handout;
    private int durationSec;
    private int viewCount;
    private String status;
    private int sortNo;
    private int progress;
    private String videoPath;
    private String audioPath;
    private String textbookEdition;
    private String searchText;
    private String auditStatus;
    private String auditRemark;
    private Long auditedBy;
    private java.util.Date auditedAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public long getTeacherId() { return teacherId; }
    public void setTeacherId(long teacherId) { this.teacherId = teacherId; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public String getGradeStage() { return gradeStage; }
    public void setGradeStage(String gradeStage) { this.gradeStage = gradeStage; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getCoverPath() { return coverPath; }
    public void setCoverPath(String coverPath) { this.coverPath = coverPath; }
    public String getHandout() { return handout; }
    public void setHandout(String handout) { this.handout = handout; }
    public int getDurationSec() { return durationSec; }
    public void setDurationSec(int durationSec) { this.durationSec = durationSec; }
    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getSortNo() { return sortNo; }
    public void setSortNo(int sortNo) { this.sortNo = sortNo; }
    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }

    public String getTypeLabel() {
        if ("VIDEO".equals(type)) return "视频";
        if ("AUDIO".equals(type)) return "音频";
        if ("TEXT".equals(type)) return "图文";
        return type;
    }

    public String getCoverChar() {
        if ("VIDEO".equals(type)) return "视";
        if ("AUDIO".equals(type)) return "听";
        if ("TEXT".equals(type)) return "文";
        return "课";
    }

    public String getDurationText() {
        int sec = Math.max(durationSec, 0);
        int m = sec / 60;
        int s = sec % 60;
        return String.format("%d:%02d", m, s);
    }

    public String getStatusLabel() {
        if ("PUBLISHED".equals(status)) return "已发布";
        if ("DRAFT".equals(status)) return "草稿";
        if ("OFFLINE".equals(status)) return "已下架";
        return status;
    }

    public String getVideoPath() { return videoPath; }
    public void setVideoPath(String videoPath) { this.videoPath = videoPath; }
    public String getAudioPath() { return audioPath; }
    public void setAudioPath(String audioPath) { this.audioPath = audioPath; }
    public String getTextbookEdition() { return textbookEdition; }
    public void setTextbookEdition(String textbookEdition) { this.textbookEdition = textbookEdition; }
    public String getSearchText() { return searchText; }
    public void setSearchText(String searchText) { this.searchText = searchText; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
    public String getAuditRemark() { return auditRemark; }
    public void setAuditRemark(String auditRemark) { this.auditRemark = auditRemark; }
    public Long getAuditedBy() { return auditedBy; }
    public void setAuditedBy(Long auditedBy) { this.auditedBy = auditedBy; }
    public java.util.Date getAuditedAt() { return auditedAt; }
    public void setAuditedAt(java.util.Date auditedAt) { this.auditedAt = auditedAt; }

    public boolean isPubliclyVisible() {
        return "PUBLISHED".equals(status) && "APPROVED".equals(auditStatus);
    }

    public String getAuditStatusLabel() {
        if ("APPROVED".equals(auditStatus)) return "审核通过";
        if ("REJECTED".equals(auditStatus)) return "审核驳回";
        if ("PENDING".equals(auditStatus)) return "待审核";
        return auditStatus == null ? "待审核" : auditStatus;
    }

    /** 组合展示状态：审核优先级高于上下架状态，方便教师理解为何未上线 */
    public String getDisplayStatusLabel() {
        if ("REJECTED".equals(auditStatus)) return "审核驳回";
        if ("PUBLISHED".equals(status) && !"APPROVED".equals(auditStatus)) return "待审核";
        return getStatusLabel();
    }
}
