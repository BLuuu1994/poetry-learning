package com.gsw.bean;

import java.util.Date;

public class AnswerRecord {
    private long id;
    private long userId;
    private int questionId;
    private String paperNo;
    private String userAnswer;
    private int isCorrect;
    private int costSeconds;
    private Date createdAt;
    private String stem;
    private String poemTitle;
    private String questionType;
    private Integer essayScore;
    private String teacherComment;
    private Long gradedBy;
    private Date gradedAt;
    private String studentName;
    private String answer;
    private Integer poemId;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public int getQuestionId() { return questionId; }
    public void setQuestionId(int questionId) { this.questionId = questionId; }
    public String getPaperNo() { return paperNo; }
    public void setPaperNo(String paperNo) { this.paperNo = paperNo; }
    public String getUserAnswer() { return userAnswer; }
    public void setUserAnswer(String userAnswer) { this.userAnswer = userAnswer; }
    public int getIsCorrect() { return isCorrect; }
    public void setIsCorrect(int isCorrect) { this.isCorrect = isCorrect; }
    public int getCostSeconds() { return costSeconds; }
    public void setCostSeconds(int costSeconds) { this.costSeconds = costSeconds; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public String getStem() { return stem; }
    public void setStem(String stem) { this.stem = stem; }
    public String getPoemTitle() { return poemTitle; }
    public void setPoemTitle(String poemTitle) { this.poemTitle = poemTitle; }
    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }

    public Integer getEssayScore() { return essayScore; }
    public void setEssayScore(Integer essayScore) { this.essayScore = essayScore; }
    public String getTeacherComment() { return teacherComment; }
    public void setTeacherComment(String teacherComment) { this.teacherComment = teacherComment; }
    public Long getGradedBy() { return gradedBy; }
    public void setGradedBy(Long gradedBy) { this.gradedBy = gradedBy; }
    public Date getGradedAt() { return gradedAt; }
    public void setGradedAt(Date gradedAt) { this.gradedAt = gradedAt; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public Integer getPoemId() { return poemId; }
    public void setPoemId(Integer poemId) { this.poemId = poemId; }
}
