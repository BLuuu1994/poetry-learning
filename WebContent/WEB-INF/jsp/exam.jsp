<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="loginUrl" value="/login">
    <c:param name="redirect" value="${ctx}/exam?poemId=${poem.id}"/>
</c:url>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span>
            <a href="${ctx}/detail?id=${poem.id}"><c:out value="${poem.title}"/></a><span class="sep">›</span>
            <span class="current">课后练习</span>
        </nav>
        <h1>《<c:out value="${poem.title}"/>》课后练习</h1>
        <p class="sub">共 ${questions.size()} 题：单选、填空与简答。答完即可交卷，客观题即时判分，简答题由教师批阅。</p>
    </div>
</div>

<div class="container">
    <div class="exam-layout">
        <c:choose>
            <c:when test="${empty questions}">
                <div class="empty">
                    <span class="empty-mark" aria-hidden="true">无</span>
                    <p>这一篇暂时还没有配套练习。</p>
                    <a class="text-link" href="${ctx}/detail?id=${poem.id}">返回诗文</a>
                </div>
            </c:when>
            <c:otherwise>
                <form id="examForm" action="${ctx}/exam" method="post" novalidate data-submitted="${not empty examResult}">
                            <input type="hidden" name="_csrf" value="${_csrf}"/>
                    <input type="hidden" name="poemId" value="${poem.id}">
                    <input type="hidden" name="formToken" value="${formToken}">
                    <input type="hidden" name="costSeconds" id="costSeconds" value="0">

                    <c:if test="${not empty examResult}">
                        <div class="exam-result" style="margin-top:0;margin-bottom:24px">
                            <h3>已交卷</h3>
                            <p><span class="score">${examResult.score}</span>分（客观题，满分 80）+ 简答题已提交，待教师批阅。</p>
                            <p>客观题答对 ${examResult.rightCount} / ${examResult.objectiveCount} 题；答题记录已保存，错题会进入错题本。</p>
                        </div>
                    </c:if>

                    <div class="exam-paper-head">
                        <h2>答题卡</h2>
                        <span class="paper-meta">客观题满分 80 分 · 简答题 20 分（待批阅，不进错题本）</span>
                    </div>

                    <c:forEach var="q" items="${questions}" varStatus="st">
                        <article class="question ${not empty examResult ? 'reviewed' : ''}">
                            <div class="q-head">
                                <span class="q-no">${st.index + 1}</span>
                                <p class="q-stem"><c:out value="${q.stem}"/></p>
                                <span class="q-type"><c:out value="${q.typeLabel}"/></span>
                            </div>

                            <c:choose>
                                <c:when test="${q.type eq 'SINGLE'}">
                                    <div class="options">
                                        <c:forEach var="o" items="${q.options}">
                                            <label class="option">
                                                <input type="radio" name="q_${q.id}" value="<c:out value='${o.label}'/>">
                                                <span class="letter"><c:out value="${o.label}"/></span>
                                                <c:out value="${o.content}"/>
                                            </label>
                                        </c:forEach>
                                    </div>
                                </c:when>
                                <c:when test="${q.type eq 'BLANK'}">
                                    <input class="answer-input" type="text" name="q_${q.id}" placeholder="请填写下一句" autocomplete="off" aria-label="第 ${st.index + 1} 题答案">
                                </c:when>
                                <c:otherwise>
                                    <textarea class="essay-input" name="q_${q.id}" maxlength="480" placeholder="写下你的理解，建议 40–480 字" aria-label="第 ${st.index + 1} 题答案"></textarea>
                                </c:otherwise>
                            </c:choose>

                            <c:if test="${not empty q.analysis}">
                                <div class="analysis"><b>解析</b><c:out value="${q.analysis}"/></div>
                            </c:if>
                        </article>
                    </c:forEach>

                    <div class="exam-bar">
                        <span class="exam-count">
                            已答 <strong id="answeredCount">0</strong> / 共 <strong>${questions.size()}</strong> 题
                            <c:if test="${empty sessionScope.loginUser}">
                                · <a href="${loginUrl}" style="color:var(--accent)">登录后交卷会记录成绩</a>
                            </c:if>
                        </span>
                        <button class="btn btn-primary" type="submit" id="submitPaper" disabled>还有 ${questions.size()} 题未答</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
