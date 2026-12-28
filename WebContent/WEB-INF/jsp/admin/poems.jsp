<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>诗文内容管理</h1>
        <p class="sub">支持查询全部在库诗文（含已下架篇目），编辑标题、名句、译文、赏析、背景并维护上下架状态。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <form class="filter-bar" method="get" action="${ctx}/admin/poems">
                <input type="text" name="keyword" placeholder="篇名 / 作者名（38 万篇模糊查询稍慢，建议精确输入）" value="<c:out value='${filterKeyword}'/>" style="min-width:300px">
                <select name="status">
                    <option value="" ${empty filterStatus ? 'selected' : ''}>全部状态</option>
                    <option value="1" ${filterStatus eq '1' ? 'selected' : ''}>已上架</option>
                    <option value="0" ${filterStatus eq '0' ? 'selected' : ''}>已下架</option>
                </select>
                <button class="btn btn-primary btn-sm" type="submit">搜索</button>
            </form>

            <c:choose>
                <c:when test="${empty pageBean.list}"><div class="empty"><p>未找到符合条件的诗文。</p></div></c:when>
                <c:otherwise>
                    <table class="data-table">
                        <thead><tr><th>ID</th><th>篇名 / 作者</th><th>名句</th><th>状态</th><th>操作</th></tr></thead>
                        <tbody>
                        <c:forEach var="p" items="${pageBean.list}">
                            <tr>
                                <td class="t-meta">${p.id}</td>
                                <td><div class="t-title"><c:out value="${p.title}"/></div><div class="t-meta"><c:out value="${p.authorName}"/> · <c:out value="${p.dynastyName}"/></div></td>
                                <td style="max-width:280px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap"><c:out value="${p.famousLine}"/></td>
                                <td><c:choose><c:when test="${p.status eq 1}"><span class="status pub">上架中</span></c:when><c:otherwise><span class="status off">已下架</span></c:otherwise></c:choose></td>
                                <td>
                                    <a class="table-action" href="${ctx}/admin/poems?view=edit&id=${p.id}">编辑</a>
                                    <form action="${ctx}/admin/poems" method="post" class="inline-form" data-confirm="确定要${p.status eq 1 ? '下架' : '上架'}这篇诗文吗？">
                                        <input type="hidden" name="_csrf" value="${_csrf}"/>
                                        <input type="hidden" name="action" value="status">
                                        <input type="hidden" name="id" value="${p.id}">
                                        <input type="hidden" name="status" value="${p.status eq 1 ? 0 : 1}">
                                        <input type="hidden" name="redirect" value="/admin/poems?page=${pageBean.page}">
                                        <button class="table-action muted" type="submit">${p.status eq 1 ? '下架' : '上架'}</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>
<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
