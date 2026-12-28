<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/admin/courses">课程审核</a><span class="sep">›</span><span class="current">审核详情</span>
        </nav>
        <h1><c:out value="${course.title}"/></h1>
        <p class="sub">授课教师：<c:out value="${course.teacherName}"/> · 形式：<c:out value="${course.typeLabel}"/> · 学段：<c:out value="${course.gradeStage}"/> · 时长：${course.durationText}</p>
    </div>
</div>

<div class="container">
    <div class="admin-layout">
        <%@ include file="/WEB-INF/jsp/common/admin_nav.jspf" %>
        <div>
            <div class="form-card">
                <h3>媒体与讲义预览（管理员预览无需等待审核）</h3>
                <p>当前状态：<span class="status ${course.auditStatus eq 'APPROVED' ? 'pub' : (course.auditStatus eq 'REJECTED' ? 'reject' : 'pending')}">${course.auditStatusLabel}</span>
                    发布状态：<strong>${course.statusLabel}</strong> · 学习人次：${course.viewCount}</p>
                <c:if test="${not empty course.auditRemark}"><p class="form-help">最近审核备注：<c:out value="${course.auditRemark}"/></p></c:if>

                <c:if test="${course.type eq 'VIDEO'}">
                    <c:choose>
                        <c:when test="${not empty course.videoPath}">
                            <video id="courseVideoPlayer" class="media-player" controls preload="metadata" src="${ctx}${course.videoPath}">您的浏览器不支持视频播放</video>
                        </c:when>
                        <c:otherwise><div class="notice-banner reject">该视频课程尚未上传视频文件，可直接驳回要求教师补传。</div></c:otherwise>
                    </c:choose>
                </c:if>
                <c:if test="${course.type eq 'AUDIO' and not empty course.audioPath}">
                    <audio class="media-player" style="background:transparent" controls src="${ctx}${course.audioPath}"></audio>
                </c:if>

                <div class="prose" style="margin-top:12px"><p><strong>简介：</strong><c:out value="${course.summary}"/></p></div>
                <div class="prose"><p><strong>讲义：</strong></p><div style="white-space:pre-wrap;background:#fafafa;padding:12px;border-radius:6px"><c:out value="${course.handout}"/></div></div>

                <c:if test="${not empty coursePoems}">
                    <p style="margin-top:10px"><strong>关联诗文：</strong>
                    <c:forEach var="p" items="${coursePoems}"><span class="tag-pill"><c:out value="${p.title}"/></span></c:forEach></p>
                </c:if>
            </div>

            <div class="form-card">
                <h3>审核处理</h3>
                <form action="${ctx}/admin/courses" method="post" class="form-row">
                    <input type="hidden" name="_csrf" value="${_csrf}"/>
                    <input type="hidden" name="courseId" value="${course.id}">
                    <input type="hidden" name="redirect" value="/admin/course/detail?id=${course.id}">
                    <label for="remark">审核意见（驳回时必填，将作为原因反馈给教师）</label>
                    <input type="text" id="remark" name="remark" maxlength="255" placeholder="例如：视频清晰、讲解准确，予以通过 / 第 2 分钟处口误，请修改后重新提交">
                    <div style="display:flex;gap:12px;flex-wrap:wrap;margin-top:8px">
                        <button class="btn btn-primary" type="submit" name="action" value="approve" formaction="${ctx}/admin/courses">审核通过并上线</button>
                        <button class="btn btn-ghost" type="submit" name="action" value="reject" data-confirm="确定驳回该课程吗？课程将退回草稿状态。">驳回课程</button>
                        <button class="btn btn-ghost" type="submit" name="action" value="offline" data-confirm="确定强制下架该课程吗？前台将立即不可见。">强制下架</button>
                    </div>
                </form>

                <form action="${ctx}/admin/courses" method="post" class="js-confirm-title-form" data-title="${course.title}" style="margin-top:16px;border-top:1px solid var(--line);padding-top:14px">
                    <input type="hidden" name="_csrf" value="${_csrf}"/>
                    <input type="hidden" name="courseId" value="${course.id}">
                    <input type="hidden" name="action" value="delete">
                    <input type="hidden" name="redirect" value="/admin/courses">
                    <input type="hidden" name="confirmTitle" value="">
                    <button class="table-action muted" type="submit">删除该违规课程（含媒体文件清理，需二次输入标题确认）</button>
                </form>
            </div>
        </div>
    </div>
</div>
<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
