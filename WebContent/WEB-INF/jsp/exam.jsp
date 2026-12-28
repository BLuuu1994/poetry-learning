<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="loginUrl" value="/login">
    <c:param name="redirect" value="${ctx}/exam?poemId=${poem.id}"/>
</c:url>
<c:url var="retryUrl" value="/exam">
    <c:if test="${examMode eq 'wrong'}"><c:param name="mode" value="wrong"/></c:if>
    <c:if test="${poem.id > 0}"><c:param name="poemId" value="${poem.id}"/></c:if>
</c:url>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span>
            <c:choose>
                <c:when test="${examMode eq 'wrong'}">
                    <a href="${ctx}/mine#wrong">错题本</a><span class="sep">›</span><span class="current">错题重练</span>
                </c:when>
                <c:otherwise>
                    <a href="${ctx}/detail?id=${poem.id}"><c:out value="${poem.title}"/></a><span class="sep">›</span><span class="current">课后练习</span>
                </c:otherwise>
            </c:choose>
        </nav>
        <c:choose>
            <c:when test="${examMode eq 'wrong'}">
                <h1>错题重练<c:if test="${poem.id > 0 and not empty poem.title and poem.title ne '错题重练'}"> · 《<c:out value="${poem.title}"/>》</c:if></h1>
                <p class="sub">按每道题最近一次作答统计待攻克错题；答对后会自动移出待攻克列表。当前全站剩余待攻克 <strong>${remainingWrong}</strong> 题，已攻克 <strong>${conqueredWrong}</strong> 题。</p>
            </c:when>
            <c:otherwise>
                <h1>《<c:out value="${poem.title}"/>》课后练习</h1>
                <p class="sub">共 ${questions.size()} 题：单选、填空与简答。答完交卷后立即显示得分、正确答案与解析（答题前不展示解析）。
                    <c:if test="${not empty sessionScope.loginUser}"> · <a href="${ctx}/exam?mode=wrong" style="color:var(--accent);font-weight:600">去错题重练（待攻克 ${remainingWrong} 题）→</a></c:if>
                </p>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<div class="container">
    <div class="exam-layout">
        <c:choose>
            <c:when test="${empty questions}">
                <div class="empty">
                    <span class="empty-mark" aria-hidden="true">${examMode eq 'wrong' ? '清' : '无'}</span>
                    <c:choose>
                        <c:when test="${examMode eq 'wrong'}">
                            <p><strong>当前没有需要重练的错题，太棒了！</strong></p>
                            <p style="color:var(--muted)">做错过的客观题答对后会自动移出这里，继续保持。</p>
                            <a class="btn btn-primary" href="${ctx}/required" style="margin-top:10px">去课内必学刷题</a>
                        </c:when>
                        <c:otherwise>
                            <p>这一篇暂时还没有配套练习。</p>
                            <a class="text-link" href="${ctx}/detail?id=${poem.id}">返回诗文</a>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:when>
            <c:otherwise>
                <form id="examForm" action="${ctx}/exam" method="post" novalidate data-submitted="${not empty examResult}">
                    <input type="hidden" name="_csrf" value="${_csrf}"/>
                    <input type="hidden" name="mode" value="${examMode}"/>
                    <input type="hidden" name="poemId" value="${poem.id}">
                    <input type="hidden" name="formToken" value="${formToken}">
                    <input type="hidden" name="costSeconds" id="costSeconds" value="0">

                    <c:if test="${not empty examResult}">
                        <div class="exam-result" style="margin-top:0;margin-bottom:24px">
                            <h3>${examMode eq 'wrong' ? '错题重练已交卷' : '已交卷'}</h3>
                            <p>客观题得分 <span class="score">${examResult.score}</span> / 80
                                <c:choose>
                                    <c:when test="${examResult.essayCount > 0}">+ 简答题已提交，待教师批阅</c:when>
                                </c:choose>
                            </p>
                            <p>客观题答对 ${examResult.rightCount} / ${examResult.objectiveCount} 题；你的作答、正确答案与解析如下。</p>
                            <div style="margin-top:12px;display:flex;gap:10px;flex-wrap:wrap">
                                <a class="btn btn-primary btn-sm" href="${retryUrl}">${examMode eq 'wrong' ? '再练一轮剩余错题' : '重新练习本卷'}</a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/mine#wrong">查看错题本</a>
                            </div>
                        </div>
                    </c:if>

                    <div class="exam-paper-head">
                        <h2>${not empty examResult ? '答题解析' : '答题卡'}</h2>
                        <span class="paper-meta">客观题满分 80 分 · 简答题 20 分（待教师批阅，不进错题本）</span>
                    </div>

                    <c:forEach var="q" items="${questions}" varStatus="st">
                        <c:set var="ua" value="${examResult.answers[q.id]}"/>
                        <c:set var="judg" value="${examResult.judgments[q.id]}"/>
                        <article class="question ${not empty examResult ? 'reviewed' : ''}">
                            <div class="q-head">
                                <span class="q-no">${st.index + 1}</span>
                                <p class="q-stem">
                                    <c:if test="${not empty q.poemTitle and examMode eq 'wrong'}"><span style="color:var(--teal);font-size:13px;margin-right:6px">《<c:out value="${q.poemTitle}"/>》</span></c:if>
                                    <c:out value="${q.stem}"/>
                                </p>
                                <span class="q-type"><c:out value="${q.typeLabel}"/></span>
                                <c:if test="${not empty examResult and q.type ne 'ESSAY'}">
                                    <span class="status ${judg ? 'pub' : 'reject'}" style="margin-left:6px">${judg ? '✓ 答对' : '✗ 答错'}</span>
                                </c:if>
                                <c:if test="${not empty examResult and q.type eq 'ESSAY'}">
                                    <span class="status pending" style="margin-left:6px">待批阅</span>
                                </c:if>
                            </div>

                            <c:choose>
                                <c:when test="${q.type eq 'SINGLE'}">
                                    <div class="options">
                                        <c:forEach var="o" items="${q.options}">
                                            <label class="option ${not empty examResult and o.label eq q.answer ? 'is-correct-opt' : ''}">
                                                <input type="radio" name="q_${q.id}" value="<c:out value='${o.label}'/>"
                                                       ${not empty examResult and ua eq o.label ? 'checked' : ''} ${not empty examResult ? 'disabled' : ''}>
                                                <span class="letter"><c:out value="${o.label}"/></span>
                                                <c:out value="${o.content}"/>
                                                <c:if test="${not empty examResult and o.label eq q.answer}"><small style="color:#2f6b4f;margin-left:6px">（正确答案）</small></c:if>
                                            </label>
                                        </c:forEach>
                                    </div>
                                </c:when>
                                <c:when test="${q.type eq 'BLANK'}">
                                    <input class="answer-input" type="text" name="q_${q.id}" value="<c:out value='${ua}'/>" placeholder="请填写下一句" autocomplete="off" aria-label="第 ${st.index + 1} 题答案" ${not empty examResult ? 'readonly' : ''}>
                                    <c:if test="${not empty examResult}"><p class="form-help" style="margin-top:6px">参考答案：<strong><c:out value="${q.answer}"/></strong></p></c:if>
                                </c:when>
                                <c:otherwise>
                                    <textarea class="essay-input" name="q_${q.id}" maxlength="480" placeholder="写下你的理解，建议 40–480 字" aria-label="第 ${st.index + 1} 题答案" ${not empty examResult ? 'readonly' : ''}><c:out value="${ua}"/></textarea>
                                    <c:if test="${not empty examResult}"><p class="form-help" style="margin-top:6px">参考要点：<c:out value="${q.answer}"/></p></c:if>
                                </c:otherwise>
                            </c:choose>

                            <c:if test="${not empty examResult and not empty q.analysis}">
                                <div class="analysis"><b>解析</b><c:out value="${q.analysis}"/></div>
                            </c:if>
                        </article>
                    </c:forEach>

                    <div class="exam-bar">
                        <span class="exam-count">
                            <c:choose>
                                <c:when test="${not empty examResult}">本卷已完成 · 点击下方按钮可再次练习</c:when>
                                <c:otherwise>
                                    已答 <strong id="answeredCount">0</strong> / 共 <strong>${questions.size()}</strong> 题
                                    <c:if test="${empty sessionScope.loginUser}">
                                        · <a href="${loginUrl}" style="color:var(--accent)">登录后交卷会记录成绩</a>
                                    </c:if>
                                </c:otherwise>
                            </c:choose>
                        </span>
                        <c:choose>
                            <c:when test="${not empty examResult}">
                                <a class="btn btn-primary" href="${retryUrl}">${examMode eq 'wrong' ? '再练一轮剩余错题' : '再做一遍'}</a>
                            </c:when>
                            <c:otherwise>
                                <button class="btn btn-primary" type="submit" id="submitPaper" disabled>还有 ${questions.size()} 题未答</button>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
