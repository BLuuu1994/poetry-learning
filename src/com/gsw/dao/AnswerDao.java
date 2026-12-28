package com.gsw.dao;

import com.gsw.bean.AnswerRecord;
import java.util.List;

public interface AnswerDao {
    void insert(AnswerRecord record);
    /** 在单个数据库事务中批量写入一份答卷的全部作答记录，任一条失败整体回滚 */
    void insertBatch(java.util.List<AnswerRecord> records);
    List<AnswerRecord> findWrongByUser(long userId);
    int countWrongByUser(long userId);
}
