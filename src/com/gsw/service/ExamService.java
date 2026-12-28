package com.gsw.service;

import com.gsw.bean.ExamResult;
import com.gsw.bean.Question;
import java.util.List;
import java.util.Map;

public interface ExamService {
    List<Question> questions(int poemId);
    ExamResult submit(long userId, int poemId, Map<Integer, String> answers);
    /** 带用时与一次性表单令牌的交卷；formToken 绑定批次号，重复提交抛 DuplicateSubmitException */
    ExamResult submit(long userId, int poemId, Map<Integer, String> answers, int costSeconds, String formToken);
}
