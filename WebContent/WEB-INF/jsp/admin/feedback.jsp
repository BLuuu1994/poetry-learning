<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>评论与公开笔记审核</h1>
        <p class="sub">用户发表的课程评论与勾选公开的笔记默认处于待审核状态，审核通过后才在前台展示。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <div class="filter-bar">
                <a class="btn btn-sm ${empty filterAuditStatus ? 'btn-primary' : 'btn-ghost'}" href="${ctx}/admin/feedback">全部</a>
                <a class="btn btn-sm ${filterAuditStatus eq 'PENDING' ? 'btn-primary' : 'btn-ghost'}" href="${ctx}/admin/feedback?auditStatus=PENDING">只看待审核</a>
                <a class="btn btn-sm ${filterAuditStatus eq 'APPROVED' ? 'btn-primary' : 'btn-ghost'}" href="${ctx}/admin/feedback?auditStatus=APPROVED">已通过</a>
                <a class="btn btn-sm ${filterAuditStatus eq 'REJECTED' ? 'btn-primary' : 'btn-ghost'}" href="${ctx}/admin/feedback?auditStatus=REJECTED">已驳回</a>
            </div>

            <div class="form-card">
                <h3>课程评论（共 ${comments.total} 条符合条件）</h3>
                <c:choose>
                    <c:when test="${empty comments.list}"><p class="form-help">暂无符合条件的评论。</p></c:when>
                    <c:otherwise>
                        <table class="data-table">
                            <thead><tr><th>评论内容 / 所属课程</th><th>用户</th><th>状态</th><th>操作</th></tr></thead>
                            <tbody>
                            <c:forEach var="cm" items="${comments.list}">
                                <tr>
                                    <td style="max-width:420px">
                                        <div><c:out value="${cm.content}"/></div>
                                        <div class="t-meta">所属：<c:out value="${cm.courseTitle}"/>（#${cm.courseId}）</div>
                                    </td>
                                    <td><c:out value="${cm.userName}"/></td>
                                    <td><span class="status ${cm.auditStatus eq 'APPROVED' ? 'pub' : (cm.auditStatus eq 'REJECTED' ? 'reject' : 'pending')}">${cm.statusLabel}</span></td>
                                    <td>
                                        <form action="${ctx}/admin/feedback" method="post" class="inline-form">
                                            <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="id" value="${cm.id}"><input type="hidden" name="action" value="auditComment"><input type="hidden" name="result" value="APPROVED">
                                            <button class="table-action" type="submit">通过</button>
                                        </form>
                                        <form action="${ctx}/admin/feedback" method="post" class="inline-form">
                                            <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="id" value="${cm.id}"><input type="hidden" name="action" value="auditComment"><input type="hidden" name="result" value="REJECTED">
                                            <button class="table-action muted" type="submit">驳回</button>
                                        </form>
                                        <form action="${ctx}/admin/feedback" method="post" class="inline-form" data-confirm="确定删除该评论及其回复吗？">
                                            <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="id" value="${cm.id}"><input type="hidden" name="action" value="deleteComment">
                                            <button class="table-action muted" type="submit">删除</button>
                                        </form>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </c:otherwise>
                </c:choose>
            </div>

            <div class="form-card">
                <h3>公开笔记（共 ${notes.total} 条符合条件）</h3>
                <c:choose>
                    <c:when test="${empty notes.list}"><p class="form-help">暂无申请公开的笔记。</p></c:when>
                    <c:otherwise>
                        <table class="data-table">
                            <thead><tr><th>笔记内容</th><th>篇目 / 作者</th><th>状态</th><th>操作</th></tr></thead>
                            <tbody>
                            <c:forEach var="n" items="${notes.list}">
                                <tr>
                                    <td style="max-width:420px"><c:out value="${n.content}"/></td>
                                    <td class="t-meta"><c:out value="${n.poemTitle}"/><br><c:out value="${n.userName}"/></td>
                                    <td><span class="status ${n.auditStatus eq 'APPROVED' ? 'pub' : (n.auditStatus eq 'REJECTED' ? 'reject' : 'pending')}">${n.auditStatusLabel}</span></td>
                                    <td>
                                        <form action="${ctx}/admin/feedback" method="post" class="inline-form">
                                            <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="id" value="${n.id}"><input type="hidden" name="action" value="auditNote"><input type="hidden" name="result" value="APPROVED">
                                            <button class="table-action" type="submit">通过</button>
                                        </form>
                                        <form action="${ctx}/admin/feedback" method="post" class="inline-form">
                                            <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="id" value="${n.id}"><input type="hidden" name="action" value="auditNote"><input type="hidden" name="result" value="REJECTED">
                                            <button class="table-action muted" type="submit">驳回</button>
                                        </form>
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
</div>
<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
