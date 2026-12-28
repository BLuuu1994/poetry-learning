package com.gsw.dao;

public interface SearchLogDao {
    void insert(String keyword, Long userId, int hitCount);
    /** 热门搜索词（按出现次数降序） */
    java.util.List<String> hotKeywords(int limit);
}
