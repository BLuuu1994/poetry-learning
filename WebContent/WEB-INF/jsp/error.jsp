<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageTitle" value="页面走失了 · 诗词讲堂"/>
<c:set var="activeNav" value=""/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container">
    <div class="empty" style="margin-top:60px;margin-bottom:70px">
        <span class="empty-mark" aria-hidden="true">憾</span>
        <p>
            <c:choose>
                <c:when test="${not empty errorMsg}"><c:out value="${errorMsg}"/></c:when>
                <c:otherwise>页面暂时无法访问，请稍后再试。</c:otherwise>
            </c:choose>
        </p>
        <a class="text-link" href="${ctx}/home">回到首页</a>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
