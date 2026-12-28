<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container">
    <div class="page-head" style="padding-bottom:22px;border-bottom:0">
        <nav class="breadcrumb" aria-label="面包屑" style="margin-bottom:0">
            <a href="${ctx}/home">首页</a><span class="sep">›</span>
            <a href="${ctx}/course">课程中心</a><span class="sep">›</span>
            <span class="current"><c:out value="${course.title}"/></span>
        </nav>
    </div>

    <c:if test="${isPreview}">
        <div class="notice-banner">
            预览模式：当前课程尚未公开上线（状态：${course.displayStatusLabel}），仅课程教师本人或管理员可见。
            <c:if test="${sessionScope.loginUser.role eq 'ADMIN'}">
                <a href="${ctx}/admin/course/detail?id=${course.id}">前往审核页 →</a>
            </c:if>
        </div>
    </c:if>
    <c:if test="${not empty course.auditRemark and sessionScope.loginUser.role eq 'ADMIN'}">
        <div class="notice-banner">审核备注：<c:out value="${course.auditRemark}"/></div>
    </c:if>

    <div class="detail-layout">
        <article>
            <header class="poem-head">
                <h1><c:out value="${course.title}"/></h1>
                <p class="poem-meta">
                    <span><c:out value="${course.teacherName}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${course.gradeStage}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${course.typeLabel}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${course.durationText}"/></span>
                </p>
            </header>

            <c:choose>
                <c:when test="${course.type eq 'VIDEO'}">
                    <c:choose>
                        <c:when test="${not empty course.videoPath}">
                            <video id="courseVideoPlayer" class="media-player" controls controlsList="nodownload" playsinline preload="metadata"
                                   src="${ctx}${course.videoPath}" data-course-id="${course.id}" data-position="0">
                                您的浏览器不支持 HTML5 视频播放，请升级浏览器或更换浏览器访问。
                            </video>
                        </c:when>
                        <c:otherwise>
                            <div class="notice-banner">课程视频暂未上传或正在准备中。</div>
                        </c:otherwise>
                    </c:choose>
                </c:when>
                <c:when test="${course.type eq 'AUDIO'}">
                    <div class="form-card">
                        <c:choose>
                            <c:when test="${not empty course.audioPath}">
                                <audio class="media-player" style="background:transparent" controls src="${ctx}${course.audioPath}">您的浏览器不支持音频播放。</audio>
                            </c:when>
                            <c:otherwise><div class="notice-banner">课程音频暂未上传。</div></c:otherwise>
                        </c:choose>
                    </div>
                </c:when>
            </c:choose>

            <div class="poem-sheet">
                <div class="prose"><p><c:out value="${course.summary}"/></p></div>
            </div>

            <c:if test="${not empty course.handout}">
                <section class="prose-block">
                    <h2>课程讲义</h2>
                    <div class="prose course-handout"><p><c:out value="${course.handout}"/></p></div>
                </section>
            </c:if>

            <section id="comments" class="prose-block">
                <h2>课程讨论（${commentCount}）</h2>
                <c:choose>
                    <c:when test="${loggedIn}">
                        <form action="${ctx}/comment" method="post" class="note-writer" style="margin-bottom:20px">
                            <input type="hidden" name="_csrf" value="${_csrf}"/>
                            <input type="hidden" name="courseId" value="${course.id}">
                            <label for="commentContent">写下你的疑问或心得（提交后需管理员审核，审核通过后公开展示）</label>
                            <textarea id="commentContent" name="content" maxlength="1000" required placeholder="友善交流，不超过 1000 字"></textarea>
                            <button class="btn btn-primary btn-sm" type="submit">发表讨论</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <p class="form-help"><a class="text-link" href="${ctx}/login">登录后参与课程讨论</a></p>
                    </c:otherwise>
                </c:choose>

                <c:choose>
                    <c:when test="${empty comments}"><p class="form-help">暂无公开评论，欢迎第一个参与讨论。</p></c:when>
                    <c:otherwise>
                        <ul class="comment-list">
                            <c:forEach var="cm" items="${comments}">
                                <li class="comment-item">
                                    <div class="comment-meta">
                                        <strong><c:out value="${cm.userName}"/></strong>
                                        <c:if test="${cm.userRole eq 'TEACHER' or cm.userRole eq 'ADMIN'}">（教师）</c:if>
                                    </div>
                                    <div><c:out value="${cm.content}"/></div>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </section>

            <c:if test="${not empty coursePoems}">
                <section class="related-block">
                    <h3>本课关联诗文</h3>
                    <div class="poem-rows">
                        <c:forEach var="p" items="${coursePoems}">
                            <a class="poem-row" href="${ctx}/detail?id=${p.id}">
                                <c:choose>
                                    <c:when test="${p.scope eq 'required'}"><span class="scope-mark" aria-hidden="true">课</span></c:when>
                                    <c:otherwise><span class="scope-mark extend" aria-hidden="true">拓</span></c:otherwise>
                                </c:choose>
                                <span class="row-body">
                                    <span class="row-title">
                                        <strong><c:out value="${p.title}"/></strong>
                                        <span class="meta"><c:out value="${p.authorName}"/> · <c:out value="${p.dynastyName}"/> · <c:out value="${p.genreName}"/></span>
                                    </span>
                                    <span class="row-line"><c:out value="${p.famousLine}"/></span>
                                </span>
                                <span class="row-arrow">精读
                                    <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                </span>
                            </a>
                        </c:forEach>
                    </div>
                </section>
            </c:if>
        </article>

        <aside class="detail-aside">
            <div class="tool-card">
                <h3>学习进度</h3>
                <div class="progress-track"><div class="progress-fill" style="width: ${course.progress}%"></div></div>
                <div class="progress-text">
                    <span>已学 <strong>${course.progress}%</strong></span>
                    <span>${course.progress > 0 ? '继续保持' : '尚未开始'}</span>
                </div>
            </div>
            <div class="tool-card">
                <h3>课程信息</h3>
                <div class="progress-text" style="margin-top:0;flex-direction:column;gap:8px;align-items:flex-start">
                    <span>授课教师：<strong><c:out value="${course.teacherName}"/></strong></span>
                    <span>适用学段：<strong><c:out value="${course.gradeStage}"/></strong></span>
                    <span>课程形式：<strong><c:out value="${course.typeLabel}"/></strong></span>
                    <span>课程时长：<strong><c:out value="${course.durationText}"/></strong></span>
                    <span>学习人次：<strong><c:out value="${course.viewCount}"/></strong></span>
                    <span>内容审核：<strong><c:out value="${course.auditStatusLabel}"/></strong></span>
                </div>
            </div>
            <c:if test="${sessionScope.loginUser != null and (sessionScope.loginUser.role eq 'ADMIN' or sessionScope.loginUser.id eq course.teacherId)}">
                <div class="tool-card">
                    <h3>教学管理</h3>
                    <div class="tool-list">
                        <a class="tool-btn" href="${ctx}/teacher/edit?id=${course.id}">编辑本课程</a>
                        <c:if test="${sessionScope.loginUser.role eq 'ADMIN'}"><a class="tool-btn" href="${ctx}/admin/course/detail?id=${course.id}">进入审核管理</a></c:if>
                    </div>
                </div>
            </c:if>
            <div class="tool-card">
                <h3>继续探索</h3>
                <div class="tool-list">
                    <a class="tool-btn" href="${ctx}/course">返回课程中心</a>
                    <a class="tool-btn" href="${ctx}/exam">去课后练习</a>
                </div>
            </div>
        </aside>
    </div>
</div>

<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
