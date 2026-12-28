package com.gsw.bean;

import java.util.Date;

public class LearningRecord {
    private long id;
    private long userId;
    private String targetType;
    private int targetId;
    private String targetTitle;
    private String targetMeta;
    private double progress;
    private int lastPosition;
    private int learnedSeconds;
    private int finished;
    private Date updatedAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public int getTargetId() { return targetId; }
    public void setTargetId(int targetId) { this.targetId = targetId; }
    public String getTargetTitle() { return targetTitle; }
    public void setTargetTitle(String targetTitle) { this.targetTitle = targetTitle; }
    public String getTargetMeta() { return targetMeta; }
    public void setTargetMeta(String targetMeta) { this.targetMeta = targetMeta; }
    public double getProgress() { return progress; }
    public void setProgress(double progress) { this.progress = progress; }
    public int getLastPosition() { return lastPosition; }
    public void setLastPosition(int lastPosition) { this.lastPosition = lastPosition; }
    public int getLearnedSeconds() { return learnedSeconds; }
    public void setLearnedSeconds(int learnedSeconds) { this.learnedSeconds = learnedSeconds; }
    public int getFinished() { return finished; }
    public void setFinished(int finished) { this.finished = finished; }
    public Date getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    public int getProgressInt() { return (int) Math.round(progress); }
}
