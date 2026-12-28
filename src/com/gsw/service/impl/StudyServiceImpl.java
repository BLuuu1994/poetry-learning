package com.gsw.service.impl;

import com.gsw.bean.AnswerRecord;
import com.gsw.bean.Favorite;
import com.gsw.bean.LearningRecord;
import com.gsw.bean.Note;
import com.gsw.dao.AnswerDao;
import com.gsw.dao.FavoriteDao;
import com.gsw.dao.LearningDao;
import com.gsw.dao.NoteDao;
import com.gsw.dao.impl.AnswerDaoImpl;
import com.gsw.dao.impl.FavoriteDaoImpl;
import com.gsw.dao.impl.LearningDaoImpl;
import com.gsw.dao.impl.NoteDaoImpl;
import com.gsw.service.StudyService;
import java.util.List;

public class StudyServiceImpl implements StudyService {

    private final FavoriteDao favoriteDao = new FavoriteDaoImpl();
    private final NoteDao noteDao = new NoteDaoImpl();
    private final LearningDao learningDao = new LearningDaoImpl();
    private final AnswerDao answerDao = new AnswerDaoImpl();
    private final com.gsw.service.SensitiveWordService wordService = new com.gsw.service.SensitiveWordService();

    @Override
    public boolean toggleFavorite(long userId, String targetType, int targetId) {
        if (favoriteDao.exists(userId, targetType, targetId)) {
            favoriteDao.delete(userId, targetType, targetId);
            return false;
        }
        // 防伪造 ID 收藏不存在的篇目/课程或越权收藏未过审内容
        if ("POEM".equals(targetType)) {
            if (new com.gsw.dao.impl.PoemDaoImpl().findById(targetId) == null) {
                throw new IllegalArgumentException("该诗文不存在或已下架，无法收藏");
            }
        } else if ("COURSE".equals(targetType)) {
            com.gsw.bean.Course c = new com.gsw.dao.impl.CourseDaoImpl().findById(targetId);
            if (c == null || !c.isPubliclyVisible()) {
                throw new IllegalArgumentException("该课程未公开或不存在，无法收藏");
            }
        }
        favoriteDao.insert(userId, targetType, targetId);
        return true;
    }

    @Override
    public boolean isFavorite(long userId, String targetType, int targetId) {
        return favoriteDao.exists(userId, targetType, targetId);
    }

    @Override
    public void addNote(long userId, Integer poemId, String quote, String content, boolean isPublic) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("笔记内容不能为空");
        }
        String cleaned = wordService.checkAndClean(content.trim());
        if (cleaned.length() > 2000) {
            throw new IllegalArgumentException("笔记内容不能超过 2000 字");
        }
        Note n = new Note();
        n.setUserId(userId);
        n.setPoemId(poemId);
        n.setQuote(quote == null ? null : quote.trim());
        n.setContent(cleaned);
        n.setIsPublic(isPublic ? 1 : 0);
        n.setAuditStatus("PENDING");
        noteDao.insert(n);
    }

    @Override
    public void recordPoemProgress(long userId, int poemId, int lineIndex, int totalLines) {
        if (totalLines <= 0) return;
        int pos = Math.max(1, Math.min(lineIndex + 1, totalLines));
        double progress = Math.round(pos * 10000.0 / totalLines) / 100.0;
        boolean finished = pos >= totalLines;
        learningDao.upsert(userId, "POEM", poemId, progress, pos, 30, finished);
        learningDao.touchDaily(userId, 0);
    }

    @Override
    public void recordCourseProgress(long userId, int courseId, int positionSec, int durationSec) {
        if (courseId <= 0 || durationSec <= 0) return;
        int pos = Math.max(0, positionSec);
        double progress = Math.min(100.0, Math.round(pos * 1000.0 / durationSec) / 10.0);
        boolean finished = pos >= durationSec * 0.9;
        learningDao.upsert(userId, "COURSE", courseId, progress, pos, 10, finished);
        learningDao.touchDaily(userId, 0);
    }

    @Override
    public LearningRecord findPoemRecord(long userId, int poemId) {
        return learningDao.findOne(userId, "POEM", poemId);
    }

    @Override
    public List<LearningRecord> records(long userId) { return learningDao.findByUser(userId); }

    @Override
    public List<Note> notes(long userId) { return noteDao.findByUser(userId); }

    @Override
    public List<AnswerRecord> wrongs(long userId) { return answerDao.findWrongByUser(userId); }

    @Override
    public List<Favorite> favorites(long userId) { return favoriteDao.findByUser(userId); }

    @Override
    public int learnedPoemCount(long userId) { return learningDao.countByUserAndType(userId, "POEM"); }

    @Override
    public int learnedSeconds(long userId) { return learningDao.sumLearnedSeconds(userId); }

    @Override
    public int wrongCount(long userId) { return answerDao.countWrongByUser(userId); }
    @Override
    public int totalWrongAttempts(long userId) { return answerDao.countTotalWrongAttempts(userId); }
    @Override
    public int conqueredWrongCount(long userId) { return answerDao.countConqueredWrong(userId); }

    @Override
    public int favoriteCount(long userId) { return favoriteDao.countByUser(userId); }

    private final com.gsw.dao.StudyPlanDao planDao = new com.gsw.dao.impl.StudyPlanDaoImpl();

    @Override
    public long addStudyPlan(long userId, int poemId, String targetDateStr) {
        if (poemId <= 0) throw new IllegalArgumentException("请选择要背诵的诗文");
        java.time.LocalDate target;
        try {
            target = java.time.LocalDate.parse(targetDateStr == null ? "" : targetDateStr.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("截止日期格式不正确，请使用 YYYY-MM-DD");
        }
        java.time.LocalDate today = java.time.LocalDate.now();
        String dateErr = com.gsw.util.StudyStatsUtil.validateTargetDate(target, today);
        if (dateErr != null) throw new IllegalArgumentException(dateErr);
        if (new com.gsw.dao.impl.PoemDaoImpl().findById(poemId) == null) {
            throw new IllegalArgumentException("该诗文不存在或已下架");
        }
        if (planDao.countDoing(userId) >= com.gsw.util.StudyStatsUtil.MAX_ACTIVE_PLANS) {
            throw new IllegalArgumentException("进行中的背诵计划最多 " + com.gsw.util.StudyStatsUtil.MAX_ACTIVE_PLANS + " 个，请先完成一些计划");
        }
        if (planDao.existsDoing(userId, poemId)) {
            throw new IllegalArgumentException("这篇诗文已在你的背诵计划中，无需重复添加");
        }
        com.gsw.bean.StudyPlan p = new com.gsw.bean.StudyPlan();
        p.setUserId(userId);
        p.setPoemId(poemId);
        p.setTargetDate(java.sql.Date.valueOf(target));
        long id = planDao.insert(p);
        if (id <= 0) throw new IllegalArgumentException("保存背诵计划失败，请稍后重试");
        return id;
    }

    @Override
    public boolean finishPlanByOwner(long userId, long planId) {
        if (planId <= 0) return false;
        return planDao.updateStatusOwn(planId, userId, "DONE");
    }

    @Override
    public boolean reopenPlanByOwner(long userId, long planId) {
        if (planId <= 0) return false;
        if (planDao.countDoing(userId) >= com.gsw.util.StudyStatsUtil.MAX_ACTIVE_PLANS) {
            throw new IllegalArgumentException("进行中的背诵计划已达上限 " + com.gsw.util.StudyStatsUtil.MAX_ACTIVE_PLANS);
        }
        return planDao.updateStatusOwn(planId, userId, "DOING");
    }

    @Override
    public List<com.gsw.bean.StudyPlan> plans(long userId) { return planDao.findByUser(userId, 60); }

    @Override
    public boolean hasActivePlan(long userId, int poemId) { return planDao.existsDoing(userId, poemId); }

    @Override
    public int doingPlanCount(long userId) { return planDao.countDoing(userId); }

    @Override
    public List<com.gsw.util.StudyStatsUtil.HeatCell> heatmap(long userId, int days) {
        int safeDays = days <= 0 ? 84 : Math.min(84, Math.max(7, days));
        return com.gsw.util.StudyStatsUtil.buildHeatmap(learningDao.findDailyCounts(userId, safeDays - 1), java.time.LocalDate.now(), safeDays);
    }

    @Override
    public int currentStreak(long userId) {
        return com.gsw.util.StudyStatsUtil.currentStreak(activeDateSet(userId, 400), java.time.LocalDate.now());
    }

    @Override
    public int activeDaysTotal(long userId) {
        return activeDateSet(userId, 3650).size();
    }

    private java.util.Set<java.time.LocalDate> activeDateSet(long userId, int days) {
        java.util.Set<java.time.LocalDate> dates = new java.util.HashSet<>();
        for (String key : learningDao.findDailyCounts(userId, days).keySet()) {
            try { dates.add(java.time.LocalDate.parse(key)); } catch (Exception ignored) {}
        }
        return dates;
    }
}
