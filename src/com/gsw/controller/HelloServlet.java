package com.gsw.controller;

import com.gsw.util.DbUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;

/**
 * 骨架验证 Servlet：一次请求同时验证 4 条链路
 *   1) Servlet 容器正常
 *   2) UTF-8 中文不乱码
 *   3) db.properties 能读到 + MySQL 能连 + gsw_db 存在
 *   4) 转发到 JSP 正常（附带 /hello.jsp 视图）
 *
 * 访问: http://localhost:8080/gsw/hello
 */
@WebServlet("/hello")
public class HelloServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // 验证 3：数据库连通性（SELECT 1 探针，不依赖任何业务表）
        String dbStatus;
        String dbVersion = "";
        try (Connection conn = DbUtil.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT VERSION()")) {
            if (rs.next()) {
                dbVersion = rs.getString(1);
            }
            dbStatus = "OK (MySQL " + dbVersion + ")";
        } catch (SQLException e) {
            dbStatus = "FAIL: " + e.getMessage();
        }

        req.setAttribute("now", new Date());
        req.setAttribute("dbStatus", dbStatus);
        req.setAttribute("title", "古诗文讲解学习网站");

        // 验证 4：转发到 JSP（服务器端 302 内部跳转，浏览器 URL 不变）
        req.getRequestDispatcher("/WEB-INF/jsp/common/hello.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }
}
