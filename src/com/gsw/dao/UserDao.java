package com.gsw.dao;

import com.gsw.bean.User;

public interface UserDao {
    User findByUsername(String username);
    User findById(long id);
    long insert(User user);
    void updateLastLogin(long id);
}
