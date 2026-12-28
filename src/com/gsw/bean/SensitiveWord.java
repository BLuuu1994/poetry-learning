package com.gsw.bean;

import java.util.Date;

public class SensitiveWord {
    private long id;
    private String word;
    private int level;
    private Date createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getWord() { return word; }
    public void setWord(String word) { this.word = word; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public String getLevelLabel() { return level == 2 ? "拦截" : "替换"; }
}
