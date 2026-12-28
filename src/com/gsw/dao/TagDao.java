package com.gsw.dao;

import com.gsw.bean.Tag;
import java.util.List;

public interface TagDao {
    List<Tag> findAll(String category, int limit, int offset);
    long count(String category);
    List<Tag> findEnabled();
    Tag findById(int id);
    void insert(String name, String category);
    void merge(int sourceId, int targetId);
    void updateStatus(int id, int status);
    void refreshUseCounts();
}
