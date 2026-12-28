package com.gsw.bean;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

public class StudyPlan {
    private long id;
    private long userId;
    private int poemId;
    private String poemTitle;
    private String poemAuthor;
    private Date targetDate;
    private String status;
    private Date createdAt;
    private Date finishedAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public int getPoemId() { return poemId; }
    public void setPoemId(int poemId) { this.poemId = poemId; }
    public String getPoemTitle() { return poemTitle; }
    public void setPoemTitle(String poemTitle) { this.poemTitle = poemTitle; }
    public String getPoemAuthor() { return poemAuthor; }
    public void setPoemAuthor(String poemAuthor) { this.poemAuthor = poemAuthor; }
    public Date getTargetDate() { return targetDate; }
    public void setTargetDate(Date targetDate) { this.targetDate = targetDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isDone() { return "DONE".equals(status); }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public Date getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Date finishedAt) { this.finishedAt = finishedAt; }

    public String getTargetDateText() {
        return targetDate == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(targetDate);
    }

    /** 距离目标日期的天数：0 今天截止，负数表示已逾期 */
    public long getDaysLeft() {
        if (targetDate == null) return 0L;
        LocalDate target = targetDate instanceof java.sql.Date
                ? ((java.sql.Date) targetDate).toLocalDate()
                : targetDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return ChronoUnit.DAYS.between(LocalDate.now(), target);
    }

    public String getDeadlineLabel() {
        if (isDone()) return "已背熟";
        long d = getDaysLeft();
        if (d < 0) return "已逾期 " + (-d) + " 天";
        if (d == 0) return "今天截止";
        return "剩余 " + d + " 天";
    }

    public String getDeadlineCss() {
        if (isDone()) return "plan-due";
        long d = getDaysLeft();
        return d < 0 ? "plan-overdue" : (d <= 3 ? "plan-soon" : "plan-due");
    }
}
