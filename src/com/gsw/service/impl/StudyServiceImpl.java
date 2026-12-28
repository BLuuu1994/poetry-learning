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
    }

    @Override
    public void recordCourseProgress(long userId, int courseId, int positionSec, int durationSec) {
        if (courseId <= 0 || durationSec <= 0) return;
        int pos = Math.max(0, positionSec);
        double progress = Math.min(100.0, Math.round(pos * 1000.0 / durationSec) / 10.0);
        boolean finished = pos >= durationSec * 0.9;
        learningDao.upsert(userId, "COURSE", courseId, progress, pos, 10, finished);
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
    public int favoriteCount(long userId) { return favoriteDao.countByUser(userId); }
}
