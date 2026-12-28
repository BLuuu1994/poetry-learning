<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span><a href="${ctx}/teacher">教师工作台</a><span class="sep">›</span><span class="current">简答题批阅</span>
        </nav>
        <h1>简答题在线批阅</h1>
        <p class="sub">为学生的理解鉴赏题打分（0–20 分）并写评语。提交后学生端立即可见，已批阅题目不会被重复覆盖。</p>
    </div>
</div>

<div class="container">
    <div class="console-layout">
        <aside class="console-menu" aria-label="工作台菜单">
            <span class="menu-note">教学管理</span>
            <a href="${ctx}/teacher">课程管理</a>
            <a href="${ctx}/teacher/edit">+ 新建课程</a>
            <span class="menu-note">练习与批阅</span>
            <a href="${ctx}/teacher/grade?view=pending" class="${view eq 'pending' ? 'is-active' : ''}">待批阅简答 <span>${pendingEssayCount}</span></a>
            <a href="${ctx}/teacher/grade?view=graded" class="${view eq 'graded' ? 'is-active' : ''}">已批阅记录</a>
        </aside>

        <div>
            <c:if test="${empty records}">
                <div class="form-card"><p style="margin:0;color:var(--muted)">${view eq 'pending' ? '当前没有待批阅的简答题，所有学生作答都已批阅完毕。' : '暂无已批阅记录。'}</p></div>
            </c:if>

            <c:forEach var="r" items="${records}">
                <div class="form-card">
                    <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;margin-bottom:8px">
                        <div>
                            <strong><c:out value="${r.studentName}"/></strong>
                            <span style="color:var(--muted);font-size:12px;margin-left:8px">
                                <c:if test="${not empty r.poemTitle}">《<c:out value="${r.poemTitle}"/>》 · </c:if>
                                提交于 <fmt:formatDate value="${r.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                            </span>
                        </div>
                        <c:choose>
                            <c:when test="${not empty r.essayScore}">
                                <span class="status pub">得分 <c:out value="${r.essayScore}"/> / 20</span>
                            </c:when>
                            <c:otherwise>
                                <span class="status pending">待批阅</span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <p style="font-weight:600;margin:8px 0"><c:out value="${r.stem}"/></p>
                    <div class="essay-answer-box"><b style="color:var(--teal)">学生作答：</b><c:out value="${empty r.userAnswer ? '（未作答）' : r.userAnswer}"/></div>
                    <p style="font-size:13px;color:var(--muted);margin:6px 0">参考要点：<c:out value="${r.answer}"/></p>

                    <c:choose>
                        <c:when test="${view eq 'pending'}">
                            <form class="essay-grade-form" action="${ctx}/teacher/grade" method="post">
                                <input type="hidden" name="_csrf" value="${_csrf}"/>
                                <input type="hidden" name="action" value="grade"/>
                                <input type="hidden" name="view" value="${view}"/>
                                <input type="hidden" name="recordId" value="${r.id}"/>
                                <label style="font-size:13px">得分（0–20）<br/>
                                    <input type="number" name="score" min="0" max="20" step="1" required placeholder="0-20"/>
                                </label>
                                <input type="text" name="comment" maxlength="480" placeholder="填写评语（可选，不超过 480 字，违禁词将被清洗）" aria-label="教师评语"/>
                                <button class="btn btn-primary btn-sm" type="submit">提交批阅</button>
                            </form>
                        </c:when>
                        <c:otherwise>
                            <div style="margin-top:10px;padding-top:10px;border-top:1px dashed var(--line);font-size:13px">
                                <b>教师评语：</b><c:out value="${empty r.teacherComment ? '（未填写评语）' : r.teacherComment}"/>
                                <span style="color:var(--muted);margin-left:10px"><fmt:formatDate value="${r.gradedAt}" pattern="MM-dd HH:mm"/></span>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:forEach>

            <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
