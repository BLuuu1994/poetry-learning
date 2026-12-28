package com.gsw.service;

import com.gsw.bean.AnswerRecord;
import com.gsw.bean.Favorite;
import com.gsw.bean.LearningRecord;
import com.gsw.bean.Note;
import java.util.List;

public interface StudyService {
    boolean toggleFavorite(long userId, String targetType, int targetId);
    boolean isFavorite(long userId, String targetType, int targetId);
    void addNote(long userId, Integer poemId, String quote, String content, boolean isPublic);
    void recordPoemProgress(long userId, int poemId, int lineIndex, int totalLines);
    void recordCourseProgress(long userId, int courseId, int positionSec, int durationSec);
    LearningRecord findPoemRecord(long userId, int poemId);
    List<LearningRecord> records(long userId);
    List<Note> notes(long userId);
    List<AnswerRecord> wrongs(long userId);
    List<Favorite> favorites(long userId);
    int learnedPoemCount(long userId);
    int learnedSeconds(long userId);
    int wrongCount(long userId);
    int favoriteCount(long userId);
}
