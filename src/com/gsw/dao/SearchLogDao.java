package com.gsw.dao;

public interface SearchLogDao {
    void insert(String keyword, Long userId, int hitCount);
}
