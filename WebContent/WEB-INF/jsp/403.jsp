<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageTitle" value="无权访问 · 诗词讲堂"/>
<c:set var="activeNav" value=""/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container">
    <div class="empty" style="margin-top:60px;margin-bottom:70px">
        <span class="empty-mark" aria-hidden="true">禁</span>
        <p style="font-size:16px;margin-bottom:14px">403 · 无权访问</p>
        <p style="color:var(--muted)">
            <c:choose>
                <c:when test="${not empty forbiddenMsg}"><c:out value="${forbiddenMsg}"/></c:when>
                <c:otherwise>当前账号没有访问该页面的权限。</c:otherwise>
            </c:choose>
        </p>
        <div style="margin-top:18px;display:flex;gap:14px;justify-content:center">
            <a class="text-link" href="${ctx}/home">回到首页</a>
            <c:if test="${not empty sessionScope.loginUser}">
                <a class="text-link" href="${ctx}/logout">切换账号登录</a>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
