<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>标签管理</h1>
        <p class="sub">合并重复标签会将其关联的诗文、课程迁移到目标标签并停用旧标签，同时重算使用次数。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <div class="form-card">
                <h3>新增标签</h3>
                <form action="${ctx}/admin/tags" method="post" class="filter-bar" style="margin-bottom:0">
                    <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="action" value="add">
                    <input type="text" name="name" maxlength="30" required placeholder="标签名">
                    <select name="category"><option value="THEME">主题</option><option value="EXAM">考点</option><option value="COURSE">课程类型</option></select>
                    <button class="btn btn-primary btn-sm" type="submit">添加</button>
                </form>
            </div>

            <div class="form-card">
                <h3>合并重复标签（须为同一分类）</h3>
                <form action="${ctx}/admin/tags" method="post" class="filter-bar" style="margin-bottom:0" data-confirm="确定合并标签吗？旧标签将停用且不可恢复关联。">
                    <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="action" value="merge">
                    <span style="font-size:13px">源标签（停用）：</span>
                    <select name="sourceId">
                        <c:forEach var="t" items="${allTags}"><option value="${t.id}">#${t.id} ${t.name}（${t.categoryLabel}）</option></c:forEach>
                    </select>
                    <span style="font-size:13px">合并到：</span>
                    <select name="targetId">
                        <c:forEach var="t" items="${allTags}"><option value="${t.id}">#${t.id} ${t.name}（${t.categoryLabel}）</option></c:forEach>
                    </select>
                    <button class="btn btn-primary btn-sm" type="submit">执行合并</button>
                </form>
            </div>

            <div class="form-card">
                <h3>标签列表（共 ${pageBean.total} 个）</h3>
                <table class="data-table">
                    <thead><tr><th>ID</th><th>名称</th><th>分类</th><th>使用次数</th><th>状态</th></tr></thead>
                    <tbody>
                    <c:forEach var="t" items="${pageBean.list}">
                        <tr>
                            <td>${t.id}</td><td><c:out value="${t.name}"/></td><td>${t.categoryLabel}</td><td class="t-num">${t.useCount}</td>
                            <td><c:choose><c:when test="${t.status eq 1}"><span class="status pub">启用</span></c:when><c:otherwise><span class="status off">已停用</span></c:otherwise></c:choose></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
            </div>
        </div>
    </div>
</div>
<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
