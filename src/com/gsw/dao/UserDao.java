package com.gsw.dao;

import com.gsw.bean.User;

public interface UserDao {
    User findByUsername(String username);
    User findById(long id);
    long insert(User user);
    void updateAvatar(long id, String avatarPath);
    void updateLastLogin(long id);
    java.util.List<User> findForAdmin(String role, Integer status, String keyword, int limit, int offset);
    long countForAdmin(String role, Integer status, String keyword);
    void updateStatus(long id, int status);
    long countByStatus(int status);
}
