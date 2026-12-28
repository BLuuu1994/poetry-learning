package com.gsw.dao;

import com.gsw.bean.Course;
import java.util.List;

public interface CourseDao {
    List<Course> findPublished(String stage);
    List<Course> findAll();
    Course findById(int id);
    List<Course> findByPoem(int poemId);
    List<Course> findByTeacher(long teacherId);
    void incrementView(int id);
    void updateStatus(int id, String status);
}
