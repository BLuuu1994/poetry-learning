package com.gsw.bean;

public class QuestionOption {
    private int id;
    private int questionId;
    private String label;
    private String content;
    private int isCorrect;
    private int sortNo;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getQuestionId() { return questionId; }
    public void setQuestionId(int questionId) { this.questionId = questionId; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getIsCorrect() { return isCorrect; }
    public void setIsCorrect(int isCorrect) { this.isCorrect = isCorrect; }
    public int getSortNo() { return sortNo; }
    public void setSortNo(int sortNo) { this.sortNo = sortNo; }
}
