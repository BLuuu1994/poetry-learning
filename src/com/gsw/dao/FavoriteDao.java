package com.gsw.dao;

import com.gsw.bean.Favorite;
import java.util.List;

public interface FavoriteDao {
    boolean exists(long userId, String targetType, int targetId);
    void insert(long userId, String targetType, int targetId);
    void delete(long userId, String targetType, int targetId);
    List<Favorite> findByUser(long userId);
    int countByUser(long userId);
}
