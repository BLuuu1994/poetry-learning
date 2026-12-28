package com.gsw.dao.impl;

import com.gsw.bean.Attachment;
import com.gsw.dao.AttachmentDao;
import com.gsw.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

public class AttachmentDaoImpl implements AttachmentDao {

    private Attachment map(ResultSet rs) throws SQLException {
        Attachment a = new Attachment();
        a.setId(rs.getLong("id"));
        a.setOwnerId(rs.getLong("owner_id"));
        a.setBizType(rs.getString("biz_type"));
        long bizId = rs.getLong("biz_id");
        a.setBizId(rs.wasNull() ? null : bizId);
        a.setPath(rs.getString("path"));
        a.setOriginalName(rs.getString("original_name"));
        a.setSizeBytes(rs.getLong("size_bytes"));
        a.setMime(rs.getString("mime"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        return a;
    }

    @Override
    public long insert(Attachment a) {
        String sql = "INSERT INTO attachment (owner_id, biz_type, biz_id, path, original_name, size_bytes, mime) VALUES (?,?,?,?,?,?,?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, a.getOwnerId());
            ps.setString(2, a.getBizType());
            if (a.getBizId() == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, a.getBizId());
            ps.setString(4, a.getPath());
            ps.setString(5, a.getOriginalName());
            ps.setLong(6, a.getSizeBytes());
            ps.setString(7, a.getMime());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            long id = rs.next() ? rs.getLong(1) : 0;
            a.setId(id);
            return id;
        } catch (SQLException e) {
            throw new RuntimeException("保存附件记录失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public Attachment findById(long id) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT * FROM attachment WHERE id = ?");
            ps.setLong(1, id);
            rs = ps.executeQuery();
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw new RuntimeException("查询附件失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void bindBiz(long id, long bizId) {
        update("UPDATE attachment SET biz_id = ? WHERE id = ?", bizId, id);
    }

    @Override
    public void unbindBiz(long bizId, String bizType) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("UPDATE attachment SET biz_id = NULL WHERE biz_id = ? AND biz_type = ?");
            ps.setLong(1, bizId);
            ps.setString(2, bizType);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("解绑附件失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }

    @Override
    public java.util.List<Attachment> findByBiz(long bizId, String bizType) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        java.util.List<Attachment> list = new java.util.ArrayList<>();
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement("SELECT * FROM attachment WHERE biz_id = ? AND biz_type = ? ORDER BY id DESC");
            ps.setLong(1, bizId);
            ps.setString(2, bizType);
            rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询业务附件失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    @Override
    public void deleteById(long id) {
        update("DELETE FROM attachment WHERE id = ?", id);
    }

    @Override
    public long countAll() {
        return scalar("SELECT COUNT(*) FROM attachment");
    }

    @Override
    public long sumSize() {
        return scalar("SELECT COALESCE(SUM(size_bytes), 0) FROM attachment");
    }

    private long scalar(String sql) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计附件失败", e);
        } finally {
            DbUtil.close(conn, ps, rs);
        }
    }

    private void update(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DbUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新附件失败", e);
        } finally {
            DbUtil.close(conn, ps);
        }
    }
}
