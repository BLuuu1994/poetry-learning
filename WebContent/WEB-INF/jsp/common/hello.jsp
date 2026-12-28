<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>${title} — 骨架验证</title>
    <style>
        body { font-family: "Microsoft YaHei", sans-serif; max-width: 720px; margin: 60px auto; color: #333; }
        h1   { color: #8B4513; border-bottom: 2px solid #8B4513; padding-bottom: 8px; }
        .ok  { color: #2e7d32; font-weight: bold; }
        .row { padding: 10px 0; border-bottom: 1px dashed #ccc; }
        .label { display: inline-block; width: 140px; color: #666; }
    </style>
</head>
<body>
    <h1>${title} · 工程骨架已跑通</h1>

    <div class="row">
        <span class="label">Servlet 容器:</span>
        <span class="ok">OK</span> — 当前时间: ${now}
    </div>
    <div class="row">
        <span class="label">JSP + EL + JSTL:</span>
        <c:choose>
            <c:when test="${not empty dbStatus}">
                <span class="ok">OK</span> — EL 与 c:choose 正常工作
            </c:when>
            <c:otherwise>
                <span style="color:#c62828">FAIL — dbStatus 为空</span>
            </c:otherwise>
        </c:choose>
    </div>
    <div class="row">
        <span class="label">MySQL 连通:</span>
        <c:choose>
            <c:when test="${fn:startsWith(dbStatus, 'OK')}">
                <span class="ok">${dbStatus}</span>
            </c:when>
            <c:otherwise>
                <span style="color:#c62828">${dbStatus}</span>
            </c:otherwise>
        </c:choose>
    </div>

    <p style="margin-top:30px;color:#999">
        说明：本页由 HelloServlet 转发渲染。三条链路（Servlet → JSP → MySQL）全绿即骨架成立，可以开始写业务模块。
    </p>
</body>
</html>
