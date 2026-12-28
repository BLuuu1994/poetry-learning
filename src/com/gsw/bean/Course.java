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
}
