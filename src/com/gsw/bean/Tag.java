package com.gsw.bean;

public class Tag {
    private int id;
    private String name;
    private String category;
    private int useCount;
    private int status;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getUseCount() { return useCount; }
    public void setUseCount(int useCount) { this.useCount = useCount; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }

    public String getCategoryLabel() {
        if ("THEME".equals(category)) return "主题";
        if ("EXAM".equals(category)) return "考点";
        if ("COURSE".equals(category)) return "课程类型";
        return category;
    }
}
