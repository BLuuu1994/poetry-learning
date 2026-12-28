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
    /** 记录一次当日学习活跃（累加互动次数与确定的额外时长） */
    void touchDaily(long userId, int extraSeconds);
    /** 最近 days 天活跃次数：key=yyyy-MM-dd */
    Map<String, Integer> findDailyCounts(long userId, int days);
}
