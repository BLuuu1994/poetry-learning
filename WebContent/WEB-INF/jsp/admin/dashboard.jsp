<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>管理后台 · 总览看板</h1>
        <p class="sub">统筹网站课程内容、视频媒体、用户评论笔记与账号安全治理。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <div class="kpi-row" style="grid-template-columns:repeat(4,1fr)">
                <div class="kpi"><div class="k">待审核课程</div><div class="v" style="color:var(--accent)">${c[1]}<small>门</small></div></div>
                <div class="kpi"><div class="k">已公开课程</div><div class="v">${c[2]}<small>/ 共 ${c[0]} 门</small></div></div>
                <div class="kpi"><div class="k">待审评论</div><div class="v" style="color:#8a6116">${c[3]}<small>条</small></div></div>
                <div class="kpi"><div class="k">待审公开笔记</div><div class="v" style="color:#8a6116">${c[4]}<small>条</small></div></div>
            </div>
            <div class="kpi-row" style="grid-template-columns:repeat(4,1fr);margin-top:0">
                <div class="kpi"><div class="k">正常用户</div><div class="v">${c[5]}<small>人</small></div></div>
                <div class="kpi"><div class="k">禁用用户</div><div class="v">${c[6]}<small>人</small></div></div>
                <div class="kpi"><div class="k">媒体附件</div><div class="v">${c[7]}<small>个 (${attachmentMb} MB)</small></div></div>
                <div class="kpi"><div class="k">诗文库规模</div><div class="v" style="font-size:24px">${poemTotal}<small>篇</small></div></div>
            </div>

            <div class="form-card" style="margin-top:16px">
                <h3>快捷治理入口</h3>
                <div style="display:flex;flex-wrap:wrap;gap:12px">
                    <a class="btn btn-primary btn-sm" href="${ctx}/admin/courses?auditStatus=PENDING">处理待审课程（${c[1]}）</a>
                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/feedback">审核评论与公开笔记</a>
                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/poems">诗文内容上下架与编辑</a>
                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/users">用户账号管理</a>
                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/system">敏感词库与操作日志</a>
                </div>
            </div>

            <div class="form-card">
                <h3>最近 20 条管理操作留痕</h3>
                <c:choose>
                    <c:when test="${empty recentLogs}"><p class="form-help">暂无管理操作记录。</p></c:when>
                    <c:otherwise>
                        <table class="data-table">
                            <thead><tr><th>时间</th><th>操作人</th><th>动作</th><th>对象/说明</th></tr></thead>
                            <tbody>
                            <c:forEach var="log" items="${recentLogs}">
                                <tr>
                                    <td class="t-meta"><fmt:formatDate value="${log.createdAt}" pattern="MM-dd HH:mm:ss"/></td>
                                    <td><c:out value="${log.userName}"/></td>
                                    <td><span class="tag-pill"><c:out value="${log.action}"/></span></td>
                                    <td><c:out value="${log.target}"/></td>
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
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
