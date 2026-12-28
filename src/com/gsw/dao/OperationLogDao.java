package com.gsw.dao;

import com.gsw.bean.OperationLog;
import java.util.List;

public interface OperationLogDao {
    void insert(Long userId, String action, String target, String ip);
    List<OperationLog> find(String action, String keyword, int limit, int offset);
    long count(String action, String keyword);
}
