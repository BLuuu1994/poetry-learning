package com.gsw.dao.impl;

import com.gsw.bean.SensitiveWord;
import com.gsw.dao.SensitiveWordDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SensitiveWordDaoImpl implements SensitiveWordDao {

    @Override
    public List<SensitiveWord> findAll() {
        List<SensitiveWord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT * FROM sensitive_word ORDER BY level DESC, id ASC");
            rs = ps.executeQuery();
            while (rs.next()) {
                SensitiveWord w = new SensitiveWord();
                w.setId(rs.getLong("id"));
                w.setWord(rs.getString("word"));
                w.setLevel(rs.getInt("level"));
                w.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(w);
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询敏感词库失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void insert(String word, int level) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("INSERT INTO sensitive_word (word, level) VALUES (?, ?)");
            ps.setString(1, word);
            ps.setInt(2, level);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalArgumentException("新增敏感词失败（可能已存在）：" + word);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public void delete(long id) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("DELETE FROM sensitive_word WHERE id = ?");
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除敏感词失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
