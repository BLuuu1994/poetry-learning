package com.gsw.dao;

import com.gsw.bean.LearningRecord;
import java.util.List;
import java.util.Map;

public interface LearningDao {
    LearningRecord findOne(long userId, String targetType, int targetId);
    List<LearningRecord> findByUser(long userId);
    Map<Integer, Integer> findProgressMap(long userId, String targetType);
    void upsert(long userId, String targetType, int targetId, double progress, int lastPosition, int learnedSeconds, boolean finished);
    int countByUserAndType(long userId, String targetType);
    int sumLearnedSeconds(long userId);
}
