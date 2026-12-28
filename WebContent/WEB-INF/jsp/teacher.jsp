<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span><span class="current">教师工作台</span>
        </nav>
        <h1>教师工作台</h1>
        <p class="sub">管理我的课程、查看学习数据、维护关联诗文。仅教师与管理员可见。</p>
    </div>
</div>

<div class="container">
    <div class="console-layout">
        <aside class="console-menu" aria-label="工作台菜单">
            <span class="menu-note">教学管理</span>
            <button type="button" class="is-active">课程管理 <span>${courseCount}</span></button>
            <a href="${ctx}/course" style="display:flex;align-items:center;padding:11px 20px;font-family:var(--font-ui);font-size:13px;color:var(--ink-soft)">查看前台课程</a>
            <span class="menu-note">快捷入口</span>
            <a href="${ctx}/home" style="display:flex;align-items:center;padding:11px 20px;font-family:var(--font-ui);font-size:13px;color:var(--ink-soft)">回到前台</a>
        </aside>

        <div>
            <div class="kpi-row">
                <div class="kpi"><div class="k">我的课程</div><div class="v">${courseCount}<small>门</small></div></div>
                <div class="kpi"><div class="k">已发布</div><div class="v">${publishedCount}<small>门</small></div></div>
                <div class="kpi"><div class="k">累计学习</div><div class="v">${totalView}<small>人次</small></div></div>
                <div class="kpi"><div class="k">未发布</div><div class="v">${courseCount - publishedCount}<small>门</small></div></div>
            </div>

            <div class="console-head">
                <h2>我的课程</h2>
                <a class="btn btn-primary" href="${ctx}/course">查看前台课程</a>
            </div>

            <c:choose>
                <c:when test="${empty courses}">
                    <div class="empty">
                        <span class="empty-mark" aria-hidden="true">无</span>
                        <p>当前账号下还没有课程。</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <table class="data-table">
                        <thead>
                        <tr><th>课程</th><th>学段</th><th>状态</th><th>学习人次</th><th>操作</th></tr>
                        </thead>
                        <tbody>
                        <c:forEach var="c" items="${courses}">
                            <tr>
                                <td>
                                    <div class="t-title"><c:out value="${c.title}"/></div>
                                    <div class="t-meta"><c:out value="${c.typeLabel}"/> · <c:out value="${c.durationText}"/> · <c:out value="${c.teacherName}"/></div>
                                </td>
                                <td><c:out value="${c.gradeStage}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${c.status eq 'PUBLISHED'}"><span class="status pub">已发布</span></c:when>
                                        <c:when test="${c.status eq 'DRAFT'}"><span class="status draft">草稿</span></c:when>
                                        <c:otherwise><span class="status off">已下架</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="t-num"><c:out value="${c.viewCount}"/></td>
                                <td>
                                    <c:if test="${c.status eq 'PUBLISHED'}">
                                        <a class="table-action" href="${ctx}/course/detail?id=${c.id}">查看</a>
                                        <form action="${ctx}/teacher" method="post" style="display:inline">
                                            <input type="hidden" name="action" value="status">
                                            <input type="hidden" name="courseId" value="${c.id}">
                                            <input type="hidden" name="status" value="OFFLINE">
                                            <button class="table-action muted" type="submit">下架</button>
                                        </form>
                                    </c:if>
                                    <c:if test="${c.status ne 'PUBLISHED'}">
                                        <form action="${ctx}/teacher" method="post" style="display:inline">
                                            <input type="hidden" name="action" value="status">
                                            <input type="hidden" name="courseId" value="${c.id}">
                                            <input type="hidden" name="status" value="PUBLISHED">
                                            <button class="table-action" type="submit">${c.status eq 'DRAFT' ? '发布' : '重新上架'}</button>
                                        </form>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
