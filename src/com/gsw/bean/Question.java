package com.gsw.bean;

import java.util.ArrayList;
import java.util.List;

public class Question {
    private int id;
    private Integer poemId;
    private Integer courseId;
    private String type;
    private String stem;
    private String answer;
    private String analysis;
    private String difficulty;
    private int sortNo;
    private int status;
    private List<QuestionOption> options = new ArrayList<>();
    private String poemTitle;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Integer getPoemId() { return poemId; }
    public void setPoemId(Integer poemId) { this.poemId = poemId; }
    public Integer getCourseId() { return courseId; }
    public void setCourseId(Integer courseId) { this.courseId = courseId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getStem() { return stem; }
    public void setStem(String stem) { this.stem = stem; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public String getAnalysis() { return analysis; }
    public void setAnalysis(String analysis) { this.analysis = analysis; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public int getSortNo() { return sortNo; }
    public void setSortNo(int sortNo) { this.sortNo = sortNo; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getPoemTitle() { return poemTitle; }
    public void setPoemTitle(String poemTitle) { this.poemTitle = poemTitle; }

    public List<QuestionOption> getOptions() { return options; }
    public void setOptions(List<QuestionOption> options) { this.options = options; }

    public String getTypeLabel() {
        if ("SINGLE".equals(type)) return "单选";
        if ("BLANK".equals(type)) return "填空";
        if ("ESSAY".equals(type)) return "简答";
        return type;
    }
}
