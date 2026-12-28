<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span><span class="current">课程中心</span>
        </nav>
        <h1>课程中心</h1>
        <p class="sub">按学段挑选课程：视频精讲、音频赏析与图文讲义，配合诗文逐句学习。</p>
    </div>
</div>

<div class="container">
    <div class="course-tabs" role="tablist" aria-label="学段">
        <a class="stage-tab ${empty selectedStage ? 'is-active' : ''}" href="${ctx}/course">全部</a>
        <c:forEach var="s" items="${stages}">
            <c:url var="stageUrl" value="/course">
                <c:param name="stage" value="${s}"/>
            </c:url>
            <a class="stage-tab ${selectedStage eq s ? 'is-active' : ''}" href="${stageUrl}"><c:out value="${s}"/></a>
        </c:forEach>
    </div>
    <div class="course-tabs" aria-label="课程形式" style="margin-top:10px">
        <a class="stage-tab ${empty selectedType ? 'is-active' : ''}" href="${ctx}/course${not empty selectedStage ? '?stage='.concat(selectedStage) : ''}">全部形式</a>
        <a class="stage-tab ${selectedType eq 'VIDEO' ? 'is-active' : ''}" href="${ctx}/course?type=VIDEO${not empty selectedStage ? '&stage='.concat(selectedStage) : ''}">视频微课</a>
        <a class="stage-tab ${selectedType eq 'AUDIO' ? 'is-active' : ''}" href="${ctx}/course?type=AUDIO${not empty selectedStage ? '&stage='.concat(selectedStage) : ''}">音频讲读</a>
        <a class="stage-tab ${selectedType eq 'TEXT' ? 'is-active' : ''}" href="${ctx}/course?type=TEXT${not empty selectedStage ? '&stage='.concat(selectedStage) : ''}">图文讲义</a>
    </div>

    <div class="course-list">
        <c:choose>
            <c:when test="${empty courses}">
                <div class="empty">
                    <span class="empty-mark" aria-hidden="true">无</span>
                    <p>该学段暂时还没有已发布的课程，换一个学段看看。</p>
                    <a class="text-link" href="${ctx}/course">查看全部课程</a>
                </div>
            </c:when>
            <c:otherwise>
                <c:forEach var="c" items="${courses}">
                    <a class="course-item" href="${ctx}/course/detail?id=${c.id}" style="color:inherit;text-decoration:none">
                        <span class="course-cover ${c.id % 2 == 0 ? 'accent' : ''}" aria-hidden="true"><c:out value="${c.coverChar}"/></span>
                        <span class="ci-body">
                            <h3><c:out value="${c.title}"/></h3>
                            <span class="ci-meta">
                                <span><c:out value="${c.teacherName}"/></span>
                                <span><c:out value="${c.gradeStage}"/></span>
                                <span><c:out value="${c.typeLabel}"/></span>
                                <span><c:out value="${c.durationText}"/></span>
                            </span>
                            <span class="ci-summary" style="display:block"><c:out value="${c.summary}"/></span>
                        </span>
                        <span class="ci-side">
                            <span class="ci-type"><c:out value="${c.typeLabel}"/></span>
                            <span class="btn btn-ghost">${c.progress > 0 ? '继续学习' : '开始学习'}</span>
                            <c:if test="${c.progress > 0}">
                                <span class="ci-progress">已学 ${c.progress}%</span>
                            </c:if>
                        </span>
                    </a>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
