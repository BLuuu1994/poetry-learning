package com.gsw.dao;

import com.gsw.bean.StudyPlan;
import java.util.List;

public interface StudyPlanDao {
    List<StudyPlan> findByUser(long userId, int limit);
    int countDoing(long userId);
    boolean existsDoing(long userId, int poemId);
    long insert(StudyPlan plan);
    /** 仅允许本人更新状态，返回影响行数是否 > 0 */
    boolean updateStatusOwn(long id, long userId, String status);
}
