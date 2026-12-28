package com.gsw.dao;

import com.gsw.bean.Note;
import java.util.List;

public interface NoteDao {
    List<Note> findByUser(long userId);
    long insert(Note note);
    int countByUser(long userId);
    List<Note> findApprovedByPoem(int poemId, int limit);
    List<Note> findForAdmin(String auditStatus, int limit, int offset);
    long countForAdmin(String auditStatus);
    void updateAudit(long id, String auditStatus);
    void delete(long id);
    long countByAudit(String auditStatus);
}
