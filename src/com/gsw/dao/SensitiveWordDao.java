package com.gsw.dao;

import com.gsw.bean.SensitiveWord;
import java.util.List;

public interface SensitiveWordDao {
    List<SensitiveWord> findAll();
    void insert(String word, int level);
    void delete(long id);
}
