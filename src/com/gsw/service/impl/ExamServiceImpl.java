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
        return submit(userId, poemId, answers, 0, null);
    }

    @Override
    public ExamResult submit(long userId, int poemId, Map<Integer, String> answers, int costSeconds, String formToken) {
        List<Question> questions = questionDao.findByPoem(poemId);
        return submitQuestions(userId, questions, answers, costSeconds, formToken, "normal");
    }

    @Override
    public ExamResult submitQuestions(long userId, List<Question> questions, Map<Integer, String> answers,
                                      int costSeconds, String formToken, String mode) {
        if (answers == null) answers = new java.util.HashMap<>();
        if (questions == null) questions = new java.util.ArrayList<>();
        int safeSeconds = Math.min(Math.max(0, costSeconds), 86400);
        String token = (formToken != null && formToken.matches("^[A-Za-z0-9]{8,64}$"))
                ? formToken
                : UUID.randomUUID().toString().replace("-", "");
        boolean isWrong = "wrong".equals(mode);
        // paper_no 直接绑定一次性 formToken，配合唯一索引 (paper_no, question_id) 做数据库层幂等兜底
        String paperNo = (isWrong ? "w" : "f") + token;
        ExamResult result = new ExamResult();
        int objectiveCount = 0;
        int rightCount = 0;
        List<AnswerRecord> batch = new java.util.ArrayList<>();
        int qCount = Math.max(1, questions.size());

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            String ua = answers.get(q.getId());
            if (ua == null) ua = "";
            ua = ua.trim();
            // 防御超长输入撑爆 user_answer VARCHAR(500) 导致整卷回滚
            if (ua.length() > 480) ua = ua.substring(0, 480);
            result.getAnswers().put(q.getId(), ua);

            int correct;
            if ("SINGLE".equals(q.getType())) {
                objectiveCount++;
                correct = q.getAnswer() != null && q.getAnswer().equals(ua) ? 1 : 0;
            } else if ("BLANK".equals(q.getType())) {
                objectiveCount++;
                correct = !normalize(ua).isEmpty() && normalize(ua).equals(normalize(q.getAnswer())) ? 1 : 0;
            } else {
                // ESSAY：-1 表示待教师批阅；不进入错题本（is_correct=0 且 q.type<>'ESSAY' 双重过滤），不计入客观分
                correct = -1;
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
            // 整卷用时记录在批次首条记录，按批次 SUM 汇总即真实用时，避免逐题重复累加虚增
            r.setCostSeconds(i == 0 ? safeSeconds : 0);
            batch.add(r);
        }

        // 单事务批量写入；唯一键冲突说明同一试卷已被并发或重放提交入库
        try {
            answerDao.insertBatch(batch);
        } catch (RuntimeException e) {
            Throwable cur = e;
            while (cur != null) {
                if (cur instanceof java.sql.SQLIntegrityConstraintViolationException
                        || (cur instanceof java.sql.SQLException && "23000".equals(((java.sql.SQLException) cur).getSQLState()))) {
                    throw new com.gsw.service.DuplicateSubmitException("该试卷已提交，请勿重复交卷");
                }
                cur = cur.getCause();
            }
            throw e;
        }

        result.setObjectiveCount(objectiveCount);
        result.setRightCount(rightCount);
        result.setMode(isWrong ? "wrong" : "normal");
        result.setQuestions(new java.util.ArrayList<>(questions));
        // 客观题满分 80 分，简答题 20 分由教师后台批阅，不计入当前客观得分
        int score = objectiveCount > 0 ? (int) Math.round(rightCount * 80.0 / objectiveCount) : 0;
        result.setScore(score);
        // 记录学习活跃热力（失败不影响交卷）
        try { new com.gsw.dao.impl.LearningDaoImpl().touchDaily(userId, safeSeconds); } catch (RuntimeException ignored) {}
        return result;
    }
}
