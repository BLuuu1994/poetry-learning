package com.gsw.service.impl;

import com.gsw.bean.AnswerRecord;
import com.gsw.bean.ExamResult;
import com.gsw.bean.Question;
import com.gsw.dao.AnswerDao;
import com.gsw.dao.QuestionDao;
import com.gsw.dao.impl.AnswerDaoImpl;
import com.gsw.dao.impl.QuestionDaoImpl;
import com.gsw.service.ExamService;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ExamServiceImpl implements ExamService {

    private final QuestionDao questionDao = new QuestionDaoImpl();
    private final AnswerDao answerDao = new AnswerDaoImpl();

    @Override
    public List<Question> questions(int poemId) {
        return questionDao.findByPoem(poemId);
    }

    private String normalize(String s) {
        if (s == null) return "";
        return s.replaceAll("[\\s，。,.!！?？、；;：:]", "").trim();
    }

    @Override
    public ExamResult submit(long userId, int poemId, Map<Integer, String> answers) {
        List<Question> questions = questionDao.findByPoem(poemId);
        String paperNo = "p" + poemId + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        ExamResult result = new ExamResult();
        int objectiveCount = 0;
        int rightCount = 0;

        for (Question q : questions) {
            String ua = answers.get(q.getId());
            if (ua == null) ua = "";
            ua = ua.trim();
            result.getAnswers().put(q.getId(), ua);

            int correct = 0;
            if ("SINGLE".equals(q.getType())) {
                objectiveCount++;
                correct = q.getAnswer() != null && q.getAnswer().equals(ua) ? 1 : 0;
            } else if ("BLANK".equals(q.getType())) {
                objectiveCount++;
                correct = !normalize(ua).isEmpty() && normalize(ua).equals(normalize(q.getAnswer())) ? 1 : 0;
            } else {
                // ESSAY：仅记录，不自动判分，由教师批阅
                correct = 0;
            }

            if (correct == 1) {
                rightCount++;
                result.getJudgments().put(q.getId(), Boolean.TRUE);
            } else if (!"ESSAY".equals(q.getType())) {
                result.getJudgments().put(q.getId(), Boolean.FALSE);
            }

            AnswerRecord r = new AnswerRecord();
            r.setUserId(userId);
            r.setQuestionId(q.getId());
            r.setPaperNo(paperNo);
            r.setUserAnswer(ua);
            r.setIsCorrect(correct);
            r.setCostSeconds(0);
            answerDao.insert(r);
        }

        result.setObjectiveCount(objectiveCount);
        result.setRightCount(rightCount);
        // 客观题占 80 分（原型约定），简答题 20 分由教师批阅
        int score = objectiveCount > 0 ? (int) Math.round(rightCount * 80.0 / objectiveCount) : 0;
        result.setScore(score);
        return result;
    }
}
