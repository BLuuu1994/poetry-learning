package com.gsw.bean;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class ExamResult {
    private int score;
    private int rightCount;
    private int objectiveCount;
    private Date submittedAt = new Date();
    private Map<Integer, Boolean> judgments = new HashMap<>();
    private Map<Integer, String> answers = new HashMap<>();
    private java.util.List<com.gsw.bean.Question> questions;
    private String mode = "normal";

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getRightCount() { return rightCount; }
    public void setRightCount(int rightCount) { this.rightCount = rightCount; }
    public int getObjectiveCount() { return objectiveCount; }
    public void setObjectiveCount(int objectiveCount) { this.objectiveCount = objectiveCount; }
    public Date getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Date submittedAt) { this.submittedAt = submittedAt; }
    public Map<Integer, Boolean> getJudgments() { return judgments; }
    public void setJudgments(Map<Integer, Boolean> judgments) { this.judgments = judgments; }
    public Map<Integer, String> getAnswers() { return answers; }
    public void setAnswers(Map<Integer, String> answers) { this.answers = answers; }
    public java.util.List<com.gsw.bean.Question> getQuestions() { return questions; }
    public void setQuestions(java.util.List<com.gsw.bean.Question> questions) { this.questions = questions; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public int getEssayCount() {
        if (questions == null) return 0;
        int n = 0;
        for (com.gsw.bean.Question q : questions) if ("ESSAY".equals(q.getType())) n++;
        return n;
    }
}
