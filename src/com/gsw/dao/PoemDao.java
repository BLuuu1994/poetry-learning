package com.gsw.dao;

import com.gsw.bean.Poem;
import com.gsw.bean.PoemLine;
import java.util.List;
import java.util.Map;

public interface PoemDao {
    List<Poem> find(String scope, String dynasty, String genre, String stage, String keyword, String book, int limit, int offset);
    int count(String scope, String dynasty, String genre, String stage, String keyword, String book);
    Poem findById(int id);
    List<PoemLine> findLines(int poemId);
    List<String> findTags(int poemId);
    List<Poem> findRelated(int poemId, int limit);
    List<Poem> findByCourse(int courseId);
    void incrementView(int poemId);
    List<String> distinctDynasties();
    List<String> distinctGenres();
    List<String> distinctStages();
    List<Map<String, String>> distinctBooks();
    Map<String, Integer> countByDynasty(String scope, String book);
    Map<String, Integer> countByGenre(String scope, String book);
    Map<String, Integer> countByStage(String scope, String book);
    int countByScope(String scope);
    List<Poem> findForAdmin(String keyword, Integer status, int limit, int offset);
    long countForAdmin(String keyword, Integer status);
    Poem findAnyById(int id);
    void updateAdminContent(int id, String title, String famousLine, String translation, String appreciation, String background, String searchText);
    void updateStatus(int id, int status);
    long countByStatus(int status);
}
