package com.gsw.dao;

import com.gsw.bean.AnswerRecord;
import java.util.List;

public interface AnswerDao {
    void insert(AnswerRecord record);
    List<AnswerRecord> findWrongByUser(long userId);
    int countWrongByUser(long userId);
}
