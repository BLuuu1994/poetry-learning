<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container">
    <div class="page-head" style="padding-bottom:22px;border-bottom:0">
        <nav class="breadcrumb" aria-label="面包屑" style="margin-bottom:0">
            <a href="${ctx}/home">首页</a><span class="sep">›</span>
            <a href="${ctx}/course">课程中心</a><span class="sep">›</span>
            <span class="current"><c:out value="${course.title}"/></span>
        </nav>
    </div>

    <div class="detail-layout">
        <article>
            <header class="poem-head">
                <h1><c:out value="${course.title}"/></h1>
                <p class="poem-meta">
                    <span><c:out value="${course.teacherName}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${course.gradeStage}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${course.typeLabel}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${course.durationText}"/></span>
                </p>
            </header>

            <div class="poem-sheet">
                <div class="prose"><p><c:out value="${course.summary}"/></p></div>
            </div>

            <c:if test="${not empty course.handout}">
                <section class="prose-block">
                    <h2>课程讲义</h2>
                    <div class="prose course-handout"><p><c:out value="${course.handout}"/></p></div>
                </section>
            </c:if>

            <c:if test="${not empty coursePoems}">
                <section class="related-block">
                    <h3>本课关联诗文</h3>
                    <div class="poem-rows">
                        <c:forEach var="p" items="${coursePoems}">
                            <a class="poem-row" href="${ctx}/detail?id=${p.id}">
                                <c:choose>
                                    <c:when test="${p.scope eq 'required'}"><span class="scope-mark" aria-hidden="true">课</span></c:when>
                                    <c:otherwise><span class="scope-mark extend" aria-hidden="true">拓</span></c:otherwise>
                                </c:choose>
                                <span class="row-body">
                                    <span class="row-title">
                                        <strong><c:out value="${p.title}"/></strong>
                                        <span class="meta"><c:out value="${p.authorName}"/> · <c:out value="${p.dynastyName}"/> · <c:out value="${p.genreName}"/></span>
                                    </span>
                                    <span class="row-line"><c:out value="${p.famousLine}"/></span>
                                </span>
                                <span class="row-arrow">精读
                                    <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                </span>
                            </a>
                        </c:forEach>
                    </div>
                </section>
            </c:if>
        </article>

        <aside class="detail-aside">
            <div class="tool-card">
                <h3>学习进度</h3>
                <div class="progress-track"><div class="progress-fill" style="width: ${course.progress}%"></div></div>
                <div class="progress-text">
                    <span>已学 <strong>${course.progress}%</strong></span>
                    <span>${course.progress > 0 ? '继续保持' : '尚未开始'}</span>
                </div>
            </div>
            <div class="tool-card">
                <h3>课程信息</h3>
                <div class="progress-text" style="margin-top:0;flex-direction:column;gap:8px;align-items:flex-start">
                    <span>授课教师：<strong><c:out value="${course.teacherName}"/></strong></span>
                    <span>适用学段：<strong><c:out value="${course.gradeStage}"/></strong></span>
                    <span>课程形式：<strong><c:out value="${course.typeLabel}"/></strong></span>
                    <span>课程时长：<strong><c:out value="${course.durationText}"/></strong></span>
                    <span>学习人次：<strong><c:out value="${course.viewCount}"/></strong></span>
                </div>
            </div>
            <div class="tool-card">
                <h3>继续探索</h3>
                <div class="tool-list">
                    <a class="tool-btn" href="${ctx}/course">返回课程中心</a>
                    <a class="tool-btn" href="${ctx}/exam">去课后练习</a>
                </div>
            </div>
        </aside>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
