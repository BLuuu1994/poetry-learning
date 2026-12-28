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
        <p class="sub">新建与上传课程视频、编辑讲义与关联诗文、提交审核并跟踪审核进度。课程经管理员审核通过后公开展示。</p>
    </div>
</div>

<div class="container">
    <div class="console-layout">
        <aside class="console-menu" aria-label="工作台菜单">
            <span class="menu-note">教学管理</span>
            <a href="${ctx}/teacher" class="is-active">课程管理 <span>${courseCount}</span></a>
            <a href="${ctx}/teacher/edit">+ 新建课程</a>
            <a href="${ctx}/teacher/grade">简答题批阅 <span>${pendingEssayCount}</span></a>
            <a href="${ctx}/course">查看前台课程</a>
            <span class="menu-note">快捷入口</span>
            <c:if test="${sessionScope.loginUser.role eq 'ADMIN'}"><a href="${ctx}/admin">进入管理后台</a></c:if>
            <a href="${ctx}/home">回到前台</a>
        </aside>

        <div>
            <div class="kpi-row">
                <div class="kpi"><div class="k">我的课程</div><div class="v">${courseCount}<small>门</small></div></div>
                <div class="kpi"><div class="k">公开上线</div><div class="v">${publishedCount}<small>门</small></div></div>
                <div class="kpi"><div class="k">待审核 / 驳回</div><div class="v">${pendingCount + rejectedCount}<small>门</small></div></div>
                <div class="kpi"><div class="k">累计学习</div><div class="v">${totalView}<small>人次</small></div></div>
            </div>

            <div class="console-head">
                <h2>我的课程</h2>
                <div style="display:flex;gap:10px;flex-wrap:wrap">
                    <a class="btn btn-ghost" href="${ctx}/teacher/grade">简答题批阅<c:if test="${pendingEssayCount > 0}">（${pendingEssayCount}）</c:if></a>
                    <a class="btn btn-primary" href="${ctx}/teacher/edit">+ 新建课程 / 上传视频</a>
                </div>
            </div>

            <c:choose>
                <c:when test="${empty courses}">
                    <div class="empty">
                        <span class="empty-mark" aria-hidden="true">无</span>
                        <p>当前账号下还没有课程，点击右上角「新建课程」上传第一门微课。</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div style="overflow-x:auto">
                    <table class="data-table">
                        <thead>
                        <tr><th>课程</th><th>学段</th><th>状态</th><th>学习人次</th><th>操作</th></tr>
                        </thead>
                        <tbody>
                        <c:forEach var="c" items="${courses}">
                            <tr>
                                <td>
                                    <div class="t-title"><c:out value="${c.title}"/></div>
                                    <div class="t-meta">
                                        <c:out value="${c.typeLabel}"/> · <c:out value="${c.durationText}"/> · <c:out value="${c.teacherName}"/>
                                        <c:if test="${not empty c.videoPath}"> · 视频已上传</c:if>
                                    </div>
                                    <c:if test="${not empty c.auditRemark and c.auditStatus eq 'REJECTED'}">
                                        <div style="color:#a8322d;font-size:12px;margin-top:4px">驳回原因：<c:out value="${c.auditRemark}"/></div>
                                    </c:if>
                                </td>
                                <td><c:out value="${c.gradeStage}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${c.isPubliclyVisible()}"><span class="status pub">已公开</span></c:when>
                                        <c:when test="${c.status eq 'PUBLISHED' and c.auditStatus eq 'PENDING'}"><span class="status pending">待审核</span></c:when>
                                        <c:when test="${c.auditStatus eq 'REJECTED'}"><span class="status reject">审核驳回</span></c:when>
                                        <c:when test="${c.status eq 'OFFLINE'}"><span class="status off">已下架</span></c:when>
                                        <c:otherwise><span class="status draft">草稿</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="t-num"><c:out value="${c.viewCount}"/></td>
                                <td style="min-width:230px">
                                    <a class="table-action" href="${ctx}/teacher/edit?id=${c.id}">编辑</a>
                                    <a class="table-action" href="${ctx}/course/detail?id=${c.id}" target="_blank">预览</a>
                                    <c:choose>
                                        <c:when test="${c.isPubliclyVisible()}">
                                            <form action="${ctx}/teacher" method="post" class="inline-form" data-confirm="确定下架该课程吗？下架后学生将暂时无法访问。">
                                                <input type="hidden" name="_csrf" value="${_csrf}"/>
                                                <input type="hidden" name="action" value="status">
                                                <input type="hidden" name="courseId" value="${c.id}">
                                                <input type="hidden" name="status" value="OFFLINE">
                                                <button class="table-action muted" type="submit">下架</button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <form action="${ctx}/teacher" method="post" class="inline-form" data-confirm="确定提交审核并申请发布吗？管理员审核通过前不会公开展示。">
                                                <input type="hidden" name="_csrf" value="${_csrf}"/>
                                                <input type="hidden" name="action" value="status">
                                                <input type="hidden" name="courseId" value="${c.id}">
                                                <input type="hidden" name="status" value="PUBLISHED">
                                                <button class="table-action" type="submit">${c.auditStatus eq 'REJECTED' ? '修改后重提' : '提交审核'}</button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
                                    <form action="${ctx}/teacher" method="post" class="inline-form js-confirm-title-form" data-title="${c.title}">
                                        <input type="hidden" name="_csrf" value="${_csrf}"/>
                                        <input type="hidden" name="action" value="delete">
                                        <input type="hidden" name="courseId" value="${c.id}">
                                        <input type="hidden" name="confirmTitle" value="">
                                        <button class="table-action muted" type="submit">删除</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
