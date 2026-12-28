<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>敏感词库与操作日志</h1>
        <p class="sub">敏感词变更即时生效：级别 1 在提交内容中替换为「＊」，级别 2 直接拦截提交并提示修改。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <div class="form-card">
                <h3>敏感词库（当前 ${words.size()} 条）</h3>
                <form action="${ctx}/admin/system" method="post" class="filter-bar">
                    <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="action" value="wordAdd">
                    <input type="text" name="word" maxlength="50" required placeholder="输入敏感词">
                    <select name="level"><option value="1">级别 1：替换为＊</option><option value="2">级别 2：直接拦截</option></select>
                    <button class="btn btn-primary btn-sm" type="submit">新增并生效</button>
                </form>
                <div>
                    <c:forEach var="w" items="${words}">
                        <span class="tag-pill" title="点击右侧按钮删除">
                            <c:out value="${w.word}"/>（${w.levelLabel}）
                            <form action="${ctx}/admin/system" method="post" class="inline-form" style="display:inline">
                                <input type="hidden" name="_csrf" value="${_csrf}"/><input type="hidden" name="action" value="wordDelete"><input type="hidden" name="id" value="${w.id}">
                                <button type="submit" class="table-action muted" title="删除敏感词" style="padding:0 2px">×</button>
                            </form>
                        </span>
                    </c:forEach>
                </div>
            </div>

            <div class="form-card">
                <h3>操作留痕日志（共 ${logs.total} 条）</h3>
                <form action="${ctx}/admin/system" method="get" class="filter-bar">
                    <input type="text" name="keyword" value="<c:out value='${filterKeyword}'/>" placeholder="按动作或目标搜索">
                    <button class="btn btn-primary btn-sm" type="submit">查询</button>
                </form>
                <table class="data-table">
                    <thead><tr><th>时间</th><th>操作人</th><th>IP</th><th>动作</th><th>目标说明</th></tr></thead>
                    <tbody>
                    <c:forEach var="log" items="${logs.list}">
                        <tr>
                            <td class="t-meta"><fmt:formatDate value="${log.createdAt}" pattern="MM-dd HH:mm"/></td>
                            <td><c:out value="${log.userName}"/></td>
                            <td class="t-meta"><c:out value="${log.ip}"/></td>
                            <td><span class="tag-pill"><c:out value="${log.action}"/></span></td>
                            <td><c:out value="${log.target}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                <nav class="pagination">
                    <c:if test="${logs.hasPrev}"><a class="page-link" href="${pageBaseUrl}${logs.prevPage}">上一页</a></c:if>
                    <span class="page-info">第 ${logs.page} / ${logs.totalPages} 页</span>
                    <c:if test="${logs.hasNext}"><a class="page-link" href="${pageBaseUrl}${logs.nextPage}">下一页</a></c:if>
                </nav>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
