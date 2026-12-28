package com.gsw.service;

import com.gsw.bean.Poem;
import com.gsw.bean.PoemLine;
import java.util.List;
import java.util.Map;

public interface PoemService {
    List<Poem> list(String scope, String dynasty, String genre, String stage, String keyword, String book, int limit, int offset);
    int count(String scope, String dynasty, String genre, String stage, String keyword, String book);
    Poem detail(int id);
    List<PoemLine> lines(int id);
    List<String> tags(int id);
    List<Poem> related(int id);
    List<Poem> findByCourse(int courseId);
    void recordSearch(String keyword, Long userId, int hitCount);
    List<String> dynasties();
    List<String> genres();
    List<String> stages();
    List<Map<String, String>> books();
    Map<String, Integer> dynastyCounts(String scope, String book);
    Map<String, Integer> genreCounts(String scope, String book);
    Map<String, Integer> stageCounts(String scope, String book);
    int countScope(String scope);
    void incrementView(int id);
}
