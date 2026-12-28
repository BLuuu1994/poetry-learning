<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span><span class="current">我的学习</span>
        </nav>
        <h1>我的学习</h1>
        <p class="sub">学习进度、笔记、错题与收藏，一处收拢。</p>
    </div>
</div>

<div class="container" style="padding-top:30px">
    <div class="mine-stats">
        <div class="stat"><div class="num">${learnedPoemCount}<small>篇</small></div><div class="label">已学诗文</div></div>
        <div class="stat"><div class="num">${learnedHours}<small>小时</small></div><div class="label">累计学习</div></div>
        <div class="stat"><div class="num">${wrongCount}<small>题</small></div><div class="label">错题记录</div></div>
        <div class="stat"><div class="num">${favoriteCount}<small>篇</small></div><div class="label">我的收藏</div></div>
    </div>

    <div class="mine-tabs" role="tablist" aria-label="学习记录">
        <button class="mine-tab is-active" role="tab" data-panel="progress" aria-selected="true">学习进度</button>
        <button class="mine-tab" role="tab" data-panel="notes" aria-selected="false">我的笔记</button>
        <button class="mine-tab" role="tab" data-panel="wrong" aria-selected="false">错题本</button>
        <button class="mine-tab" role="tab" data-panel="fav" aria-selected="false">我的收藏</button>
    </div>

    <div class="mine-panel is-active" id="panel-progress">
        <c:choose>
            <c:when test="${empty records}">
                <p class="empty-inline">还没有学习记录。去 <a href="${ctx}/required" style="color:var(--accent)">课内必学</a> 读一首诗吧。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="r" items="${records}">
                    <div class="study-row">
                        <div>
                            <div class="sr-title"><c:out value="${r.targetTitle}"/></div>
                            <div class="sr-meta">
                                <c:out value="${r.targetMeta}"/>
                                · 上次学习 <fmt:formatDate value="${r.updatedAt}" pattern="MM-dd HH:mm"/>
                            </div>
                        </div>
                        <div class="bar-wrap">
                            <div class="bar"><i style="width: ${r.progressInt}%"></i></div>
                            <div class="bar-label">${r.progressInt}%</div>
                        </div>
                        <c:choose>
                            <c:when test="${r.targetType eq 'POEM'}">
                                <a class="resume" href="${ctx}/detail?id=${r.targetId}">继续学习</a>
                            </c:when>
                            <c:otherwise>
                                <a class="resume" href="${ctx}/course/detail?id=${r.targetId}">继续学习</a>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-notes">
        <c:choose>
            <c:when test="${empty notes}">
                <p class="empty-inline">还没有笔记。在诗文详情页可以随手记下你的理解。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="n" items="${notes}">
                    <div class="note-row">
                        <c:if test="${not empty n.quote}">
                            <div class="n-quote"><c:out value="${n.quote}"/></div>
                        </c:if>
                        <div class="n-body"><c:out value="${n.content}"/></div>
                        <div class="n-meta">
                            <c:if test="${not empty n.poemTitle}">《<c:out value="${n.poemTitle}"/>》 · </c:if>
                            <fmt:formatDate value="${n.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                            · ${n.isPublic == 1 ? '已公开' : '仅自己可见'}
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-wrong">
        <c:choose>
            <c:when test="${empty wrongs}">
                <p class="empty-inline">暂时没有错题记录。去 <a href="${ctx}/exam" style="color:var(--accent)">做一套练习</a> 检验一下。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="w" items="${wrongs}">
                    <div class="study-row">
                        <div>
                            <div class="sr-title"><c:out value="${w.stem}"/></div>
                            <div class="sr-meta">
                                <c:if test="${not empty w.poemTitle}">《<c:out value="${w.poemTitle}"/>》 · </c:if>
                                你的作答：<c:out value="${empty w.userAnswer ? '未作答' : w.userAnswer}"/>
                                · <fmt:formatDate value="${w.createdAt}" pattern="MM-dd HH:mm"/>
                            </div>
                        </div>
                        <div class="bar-wrap">
                            <div class="bar"><i style="width:100%;background:var(--teal)"></i></div>
                            <div class="bar-label">待订正</div>
                        </div>
                        <a class="resume" href="${ctx}/exam">重做</a>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-fav">
        <c:choose>
            <c:when test="${empty favorites}">
                <p class="empty-inline">还没有收藏。在诗文详情页点击「加入收藏」即可。</p>
            </c:when>
            <c:otherwise>
                <div class="poem-rows library">
                    <c:forEach var="f" items="${favorites}">
                        <c:choose>
                            <c:when test="${f.targetType eq 'POEM'}">
                                <a class="poem-row" href="${ctx}/detail?id=${f.targetId}">
                                    <span class="scope-mark" aria-hidden="true">藏</span>
                                    <span class="row-body">
                                        <span class="row-title"><strong><c:out value="${f.title}"/></strong></span>
                                        <span class="row-line"><c:out value="${f.meta}"/></span>
                                    </span>
                                    <span class="row-arrow">精读
                                        <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                    </span>
                                </a>
                            </c:when>
                            <c:otherwise>
                                <a class="poem-row" href="${ctx}/course/detail?id=${f.targetId}">
                                    <span class="scope-mark extend" aria-hidden="true">课</span>
                                    <span class="row-body">
                                        <span class="row-title"><strong><c:out value="${f.title}"/></strong></span>
                                        <span class="row-line"><c:out value="${f.meta}"/></span>
                                    </span>
                                    <span class="row-arrow">查看
                                        <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                    </span>
                                </a>
                            </c:otherwise>
                        </c:choose>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
