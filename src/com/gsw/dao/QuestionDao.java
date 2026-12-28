package com.gsw.dao;

import com.gsw.bean.Question;
import java.util.List;

public interface QuestionDao {
    List<Question> findByPoem(int poemId);
}
