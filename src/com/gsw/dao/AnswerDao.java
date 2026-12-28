package com.gsw.dao;

import com.gsw.bean.AnswerRecord;
import java.util.List;

public interface AnswerDao {
    void insert(AnswerRecord record);
    /** 在单个数据库事务中批量写入一份答卷的全部作答记录，任一条失败整体回滚 */
    void insertBatch(java.util.List<AnswerRecord> records);
    /** 待攻克错题（每题最新一次作答为答错的客观题） */
    List<AnswerRecord> findWrongByUser(long userId);
    /** 待攻克错题数 */
    int countWrongByUser(long userId);
    /** 累计错题记录次数（含已攻克题目的历史错题） */
    int countTotalWrongAttempts(long userId);
    /** 已攻克错题数（曾经答错但最新一次已答对） */
    int countConqueredWrong(long userId);

    // 教师简答题批阅
    List<AnswerRecord> findEssaysForTeacher(boolean pendingOnly, int limit, int offset);
    long countEssaysForTeacher(boolean pendingOnly);
    /** 仅当尚未批阅（essay_score IS NULL）时写入，防止多人重复批阅覆盖 */
    boolean gradeEssay(long id, int score, String comment, long graderId);

    // 学生学习报告
    List<AnswerRecord> findUserEssays(long userId, int limit);
    List<java.util.Map<String, Object>> findRecentPaperSummaries(long userId, int limit);
}
