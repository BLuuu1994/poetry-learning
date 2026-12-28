<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>用户管理</h1>
        <p class="sub">禁用违规账号将立即吊销其所有登录令牌；系统主管理员（ID=1）与当前登录管理员受保护不可禁用。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <form class="filter-bar" method="get" action="${ctx}/admin/users">
                <input type="text" name="keyword" placeholder="用户名 / 昵称 / 邮箱" value="<c:out value='${filterKeyword}'/>">
                <select name="role">
                    <option value="" ${empty filterRole ? 'selected' : ''}>全部角色</option>
                    <option value="STUDENT" ${filterRole eq 'STUDENT' ? 'selected' : ''}>学生</option>
                    <option value="TEACHER" ${filterRole eq 'TEACHER' ? 'selected' : ''}>教师</option>
                    <option value="ADMIN" ${filterRole eq 'ADMIN' ? 'selected' : ''}>管理员</option>
                </select>
                <select name="status">
                    <option value="" ${empty filterStatus ? 'selected' : ''}>全部状态</option>
                    <option value="1" ${filterStatus eq '1' ? 'selected' : ''}>正常</option>
                    <option value="0" ${filterStatus eq '0' ? 'selected' : ''}>已禁用</option>
                </select>
                <button class="btn btn-primary btn-sm" type="submit">查询</button>
            </form>

            <table class="data-table">
                <thead><tr><th>ID</th><th>用户</th><th>角色 / 学段</th><th>状态</th><th>操作</th></tr></thead>
                <tbody>
                <c:forEach var="u" items="${pageBean.list}">
                    <tr>
                        <td class="t-meta">${u.id}</td>
                        <td><div class="t-title"><c:out value="${u.displayName}"/></div><div class="t-meta">@<c:out value="${u.username}"/> · <c:out value="${u.email}"/></div></td>
                        <td><c:out value="${u.role}"/> / <c:out value="${u.stage}"/></td>
                        <td><c:choose><c:when test="${u.status eq 1}"><span class="status pub">正常</span></c:when><c:otherwise><span class="status reject">已禁用</span></c:otherwise></c:choose></td>
                        <td>
                            <form action="${ctx}/admin/users" method="post" class="inline-form" data-confirm="确定要${u.status eq 1 ? '禁用' : '启用'}用户「${u.username}」吗？">
                                <input type="hidden" name="_csrf" value="${_csrf}"/>
                                <input type="hidden" name="userId" value="${u.id}">
                                <input type="hidden" name="status" value="${u.status eq 1 ? 0 : 1}">
                                <input type="hidden" name="redirect" value="/admin/users?page=${pageBean.page}">
                                <button class="table-action muted" type="submit">${u.status eq 1 ? '禁用' : '启用'}</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
        </div>
    </div>
</div>
<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
