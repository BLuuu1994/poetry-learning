package com.gsw.bean;

import java.util.Date;

public class User {
    private long id;
    private String username;
    private String passwordHash;
    private String salt;
    private String nickname;
    private String role;
    private String stage;
    private String textbookEdition;
    private String studyGoal;
    private String email;
    private String avatarPath;
    private int status;
    private Date createdAt;
    private Date lastLoginAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }
    public String getTextbookEdition() { return textbookEdition; }
    public void setTextbookEdition(String textbookEdition) { this.textbookEdition = textbookEdition; }
    public String getStudyGoal() { return studyGoal; }
    public void setStudyGoal(String studyGoal) { this.studyGoal = studyGoal; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public Date getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Date lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public String getDisplayName() {
        return (nickname != null && !nickname.isEmpty()) ? nickname : username;
    }
}
