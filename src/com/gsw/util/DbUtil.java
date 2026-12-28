package com.gsw.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * JDBC 工具类：加载 db.properties，提供 Connection / 资源释放。
 * 约束（实验指导书 1.4）：所有写操作必须 PreparedStatement，本类只负责连接与关流。
 */
public class DbUtil {

    private static String driver;
    private static String url;
    private static String username;
    private static String password;

    static {
        Properties props = new Properties();
        try (InputStream in = DbUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new ExceptionInInitializerError("db.properties 未找到，请确认 src 已标记为 Sources Root");
            }
            props.load(in);
            driver = props.getProperty("jdbc.driver");
            url = props.getProperty("jdbc.url");
            username = props.getProperty("jdbc.username");
            password = props.getProperty("jdbc.password");
            // 支持环境变量覆盖，避免生产密码写入仓库（优先级高于 db.properties）
            String envUrl = System.getenv("GSW_DB_URL");
            String envUser = System.getenv("GSW_DB_USERNAME");
            String envPwd = System.getenv("GSW_DB_PASSWORD");
            if (envUrl != null && !envUrl.trim().isEmpty()) url = envUrl.trim();
            if (envUser != null && !envUser.trim().isEmpty()) username = envUser.trim();
            if (envPwd != null && !envPwd.isEmpty()) password = envPwd;
            Class.forName(driver);
        } catch (IOException | ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    /** 统一关流：null 安全，逐个 try-catch，保证一个失败不影响其他关闭 */
    public static void close(Connection conn, Statement stmt, ResultSet rs) {
        if (rs != null) { try { rs.close(); } catch (SQLException ignored) {} }
        if (stmt != null) { try { stmt.close(); } catch (SQLException ignored) {} }
        if (conn != null) { try { conn.close(); } catch (SQLException ignored) {} }
    }

    public static void close(Connection conn, Statement stmt) {
        close(conn, stmt, null);
    }
}
