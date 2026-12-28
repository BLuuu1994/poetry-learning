package com.gsw.dao;

import com.gsw.bean.Question;
import java.util.List;

public interface QuestionDao {
    List<Question> findByPoem(int poemId);
    /** 按给定 ID 顺序返回在线题目（含选项） */
    List<Question> findByIds(List<Integer> ids);
    /** 待攻克错题：每题仅取该生最新一次作答且答错（重练答对自动移出） */
    List<Question> findActiveWrongByUser(long userId, Integer poemId, int limit);
}
