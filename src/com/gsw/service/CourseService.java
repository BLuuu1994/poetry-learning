package com.gsw.service;

import com.gsw.bean.Course;
import java.util.List;

public interface CourseService {
    List<Course> listPublished(String stage, Long userId);
    Course detail(int id, Long userId);
    List<Course> findByPoem(int poemId);
    List<Course> findByTeacher(long teacherId, Long viewerId);
    List<Course> findAll(Long viewerId);
    void incrementView(int id);
    void updateStatus(int id, String status);
}
