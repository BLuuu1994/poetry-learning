package com.gsw.dao;

import com.gsw.bean.Note;
import java.util.List;

public interface NoteDao {
    List<Note> findByUser(long userId);
    long insert(Note note);
    int countByUser(long userId);
}
