package com.gsw.bean;

public class PoemLine {
    private long id;
    private int poemId;
    private int lineNo;
    private String lineText;
    private String note;
    private String trans;
    private String pinyin;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public int getPoemId() { return poemId; }
    public void setPoemId(int poemId) { this.poemId = poemId; }
    public int getLineNo() { return lineNo; }
    public void setLineNo(int lineNo) { this.lineNo = lineNo; }
    public String getLineText() { return lineText; }
    public void setLineText(String lineText) { this.lineText = lineText; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getTrans() { return trans; }
    public void setTrans(String trans) { this.trans = trans; }
    public String getPinyin() { return pinyin; }
    public void setPinyin(String pinyin) { this.pinyin = pinyin; }
}
