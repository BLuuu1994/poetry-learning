<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>课程与视频审核</h1>
        <p class="sub">审核教师提交的课程内容与视频文件。仅审核通过且状态为已发布的课程对前台学生可见。</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <form class="filter-bar" method="get" action="${ctx}/admin/courses">
                <select name="auditStatus">
                    <option value="" ${empty filterAuditStatus ? 'selected' : ''}>全部审核状态</option>
                    <option value="PENDING" ${filterAuditStatus eq 'PENDING' ? 'selected' : ''}>待审核</option>
                    <option value="APPROVED" ${filterAuditStatus eq 'APPROVED' ? 'selected' : ''}>审核通过</option>
                    <option value="REJECTED" ${filterAuditStatus eq 'REJECTED' ? 'selected' : ''}>已驳回</option>
                </select>
                <select name="status">
                    <option value="" ${empty filterStatus ? 'selected' : ''}>全部上下架状态</option>
                    <option value="PUBLISHED" ${filterStatus eq 'PUBLISHED' ? 'selected' : ''}>已发布</option>
                    <option value="DRAFT" ${filterStatus eq 'DRAFT' ? 'selected' : ''}>草稿</option>
                    <option value="OFFLINE" ${filterStatus eq 'OFFLINE' ? 'selected' : ''}>已下架</option>
                </select>
                <select name="type">
                    <option value="" ${empty filterType ? 'selected' : ''}>全部形式</option>
                    <option value="VIDEO" ${filterType eq 'VIDEO' ? 'selected' : ''}>视频</option>
                    <option value="AUDIO" ${filterType eq 'AUDIO' ? 'selected' : ''}>音频</option>
                    <option value="TEXT" ${filterType eq 'TEXT' ? 'selected' : ''}>图文</option>
                </select>
                <input type="text" name="keyword" placeholder="课程标题 / 简介 / 教师" value="<c:out value='${filterKeyword}'/>">
                <button class="btn btn-primary btn-sm" type="submit">筛选</button>
                <a class="btn btn-ghost btn-sm" href="${ctx}/admin/courses?auditStatus=PENDING">看待审核</a>
            </form>

            <c:choose>
                <c:when test="${empty pageBean.list}"><div class="empty"><p>没有符合条件的课程。</p></div></c:when>
                <c:otherwise>
                    <div style="overflow-x:auto">
                    <table class="data-table">
                        <thead><tr><th>课程</th><th>教师</th><th>上下架 / 审核</th><th>学习人次</th><th>操作</th></tr></thead>
                        <tbody>
                        <c:forEach var="c" items="${pageBean.list}">
                            <tr>
                                <td>
                                    <div class="t-title"><c:out value="${c.title}"/></div>
                                    <div class="t-meta"><c:out value="${c.typeLabel}"/> · ${c.durationText}
                                        <c:if test="${not empty c.videoPath}"> · 含视频</c:if>
                                    </div>
                                </td>
                                <td><c:out value="${c.teacherName}"/></td>
                                <td>
                                    <div class="t-meta">发布状态：${c.status}</div>
                                    <c:choose>
                                        <c:when test="${c.auditStatus eq 'APPROVED'}"><span class="status pub">审核通过</span></c:when>
                                        <c:when test="${c.auditStatus eq 'REJECTED'}"><span class="status reject">已驳回</span></c:when>
                                        <c:otherwise><span class="status pending">待审核</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="t-num">${c.viewCount}</td>
                                <td><a class="table-action" href="${ctx}/admin/course/detail?id=${c.id}">播放审核 / 详情</a></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    </div>
                    <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
