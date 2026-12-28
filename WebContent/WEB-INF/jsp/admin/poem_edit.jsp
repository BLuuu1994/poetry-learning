<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>编辑诗文 #${poem.id}</h1>
        <p class="sub">作者：<c:out value="${poem.authorName}"/> · 朝代：<c:out value="${poem.dynastyName}"/> · 体裁：<c:out value="${poem.genreName}"/> · 当前状态：${poem.status eq 1 ? '上架中' : '已下架'}</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div class="form-card">
            <h3>内容维护（保存后自动重算 search_text 检索列）</h3>
            <form action="${ctx}/admin/poems" method="post">
                <input type="hidden" name="_csrf" value="${_csrf}"/>
                <input type="hidden" name="action" value="save">
                <input type="hidden" name="id" value="${poem.id}">
                <input type="hidden" name="redirect" value="/admin/poems?view=edit&id=${poem.id}">
                <div class="form-grid">
                    <div class="form-row"><label>篇名 *</label><input type="text" name="title" required maxlength="100" value="<c:out value='${poem.title}'/>"></div>
                    <div class="form-row"><label>名句</label><input type="text" name="famousLine" maxlength="200" value="<c:out value='${poem.famousLine}'/>"></div>
                    <div class="form-row full"><label>原文（原文属公有领域，逐句对照请另维护分句表，本页不改原文以避免与分句错位）</label><textarea readonly style="background:#f5f3ef"><c:out value="${poem.content}"/></textarea></div>
                    <div class="form-row full"><label>整篇译文</label><textarea name="translation" style="min-height:150px"><c:out value="${poem.translation}"/></textarea></div>
                    <div class="form-row full"><label>赏析</label><textarea name="appreciation" style="min-height:150px"><c:out value="${poem.appreciation}"/></textarea></div>
                    <div class="form-row full"><label>创作背景</label><textarea name="background"><c:out value="${poem.background}"/></textarea></div>
                </div>
                <div style="display:flex;gap:12px;margin-top:14px">
                    <button class="btn btn-primary" type="submit">保存修改</button>
                    <a class="btn btn-ghost" href="${ctx}/admin/poems">返回诗文列表</a>
                    <c:if test="${poem.status eq 1}"><a class="btn btn-ghost" target="_blank" href="${ctx}/detail?id=${poem.id}">查看前台页面</a></c:if>
                </div>
            </form>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
