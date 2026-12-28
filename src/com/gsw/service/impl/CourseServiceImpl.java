package com.gsw.service.impl;

import com.gsw.bean.Course;
import com.gsw.dao.CourseDao;
import com.gsw.dao.LearningDao;
import com.gsw.dao.impl.CourseDaoImpl;
import com.gsw.dao.impl.LearningDaoImpl;
import com.gsw.service.CourseService;
import java.util.List;
import java.util.Map;

public class CourseServiceImpl implements CourseService {

    private final CourseDao courseDao = new CourseDaoImpl();
    private final LearningDao learningDao = new LearningDaoImpl();

    private void fillProgress(List<Course> courses, Long userId) {
        if (userId == null || courses == null || courses.isEmpty()) return;
        Map<Integer, Integer> map = learningDao.findProgressMap(userId, "COURSE");
        for (Course c : courses) {
            c.setProgress(map.getOrDefault(c.getId(), 0));
        }
    }

    @Override
    public List<Course> listPublished(String stage, Long userId) {
        List<Course> list = courseDao.findPublished(stage);
        fillProgress(list, userId);
        return list;
    }

    @Override
    public Course detail(int id, Long userId) {
        Course c = courseDao.findById(id);
        if (c != null && userId != null) {
            c.setProgress(learningDao.findProgressMap(userId, "COURSE").getOrDefault(id, 0));
        }
        return c;
    }

    @Override
    public List<Course> findByPoem(int poemId) {
        return courseDao.findByPoem(poemId);
    }

    @Override
    public List<Course> findByTeacher(long teacherId, Long viewerId) {
        List<Course> list = courseDao.findByTeacher(teacherId);
        fillProgress(list, viewerId);
        return list;
    }

    @Override
    public List<Course> findAll(Long viewerId) {
        List<Course> list = courseDao.findAll();
        fillProgress(list, viewerId);
        return list;
    }

    @Override
    public void incrementView(int id) { courseDao.incrementView(id); }

    @Override
    public void updateStatus(int id, String status) { courseDao.updateStatus(id, status); }
}
