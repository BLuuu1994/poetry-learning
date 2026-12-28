package com.gsw.service;

import com.gsw.bean.ExamResult;
import com.gsw.bean.Question;
import java.util.List;
import java.util.Map;

public interface ExamService {
    List<Question> questions(int poemId);
    ExamResult submit(long userId, int poemId, Map<Integer, String> answers);
}
