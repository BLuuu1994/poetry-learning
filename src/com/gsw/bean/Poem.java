package com.gsw.bean;

public class Poem {
    private int id;
    private String title;
    private int authorId;
    private String authorName;
    private String authorIntro;
    private int dynastyId;
    private String dynastyName;
    private Integer genreId;
    private String genreName;
    private String content;
    private String translation;
    private String appreciation;
    private String background;
    private String famousLine;
    private String gradeStage;
    private String textbookEdition;
    private String textbookVolume;
    private Integer unitNo;
    private Integer orderNo;
    private String difficulty;
    private int viewCount;
    private int status;
    private String searchText;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getAuthorId() { return authorId; }
    public void setAuthorId(int authorId) { this.authorId = authorId; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getAuthorIntro() { return authorIntro; }
    public void setAuthorIntro(String authorIntro) { this.authorIntro = authorIntro; }
    public int getDynastyId() { return dynastyId; }
    public void setDynastyId(int dynastyId) { this.dynastyId = dynastyId; }
    public String getDynastyName() { return dynastyName; }
    public void setDynastyName(String dynastyName) { this.dynastyName = dynastyName; }
    public Integer getGenreId() { return genreId; }
    public void setGenreId(Integer genreId) { this.genreId = genreId; }
    public String getGenreName() { return genreName; }
    public void setGenreName(String genreName) { this.genreName = genreName; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getTranslation() { return translation; }
    public void setTranslation(String translation) { this.translation = translation; }
    public String getAppreciation() { return appreciation; }
    public void setAppreciation(String appreciation) { this.appreciation = appreciation; }
    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }
    public String getFamousLine() { return famousLine; }
    public void setFamousLine(String famousLine) { this.famousLine = famousLine; }
    public String getGradeStage() { return gradeStage; }
    public void setGradeStage(String gradeStage) { this.gradeStage = gradeStage; }
    public String getTextbookEdition() { return textbookEdition; }
    public void setTextbookEdition(String textbookEdition) { this.textbookEdition = textbookEdition; }
    public String getTextbookVolume() { return textbookVolume; }
    public void setTextbookVolume(String textbookVolume) { this.textbookVolume = textbookVolume; }
    public Integer getUnitNo() { return unitNo; }
    public void setUnitNo(Integer unitNo) { this.unitNo = unitNo; }
    public Integer getOrderNo() { return orderNo; }
    public void setOrderNo(Integer orderNo) { this.orderNo = orderNo; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getSearchText() { return searchText; }
    public void setSearchText(String searchText) { this.searchText = searchText; }

    /** 课内必学 / 课外拓展（教材收录即为课内） */
    public String getScope() {
        return (textbookEdition != null && !textbookEdition.isEmpty()) ? "required" : "extend";
    }
    public String getScopeLabel() {
        return "required".equals(getScope()) ? "课内必学" : "课外拓展";
    }
}
