<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span>
            <a href="${ctx}/teacher">教师工作台</a><span class="sep">›</span>
            <span class="current">${course.id > 0 ? '编辑课程' : '新建课程'}</span>
        </nav>
        <h1>${course.id > 0 ? '编辑课程' : '新建课程并上传视频'}</h1>
        <p class="sub">支持 MP4 / WebM 视频（单文件最大 80MB）、MP3 / WAV 音频与 JPG / PNG 封面。保存草稿仅自己可见；提交审核后由管理员审核发布。</p>
    </div>
</div>

<div class="container" style="padding-bottom:48px">
    <c:if test="${not empty course.auditRemark and course.auditStatus eq 'REJECTED'}">
        <div class="notice-banner reject">上次审核未通过，原因：<c:out value="${course.auditRemark}"/>。请修改后重新提交审核。</div>
    </c:if>

    <form id="courseForm" action="${ctx}/teacher/edit?_csrf=${_csrf}" method="post" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="${_csrf}"/>
        <input type="hidden" name="id" value="${course.id}">
        <input type="hidden" name="submitMode" id="submitMode" value="draft"/>
        <input type="hidden" name="videoAttachmentId" id="videoAttachmentId" value="">
        <input type="hidden" name="audioAttachmentId" id="audioAttachmentId" value="">
        <input type="hidden" name="coverAttachmentId" id="coverAttachmentId" value="">

        <div class="form-card">
            <h3>一、基本信息</h3>
            <div class="form-grid">
                <div class="form-row full">
                    <label for="title">课程标题 *</label>
                    <input type="text" id="title" name="title" maxlength="120" required value="<c:out value='${course.title}'/>" placeholder="例如：《登高》精讲：沉郁顿挫的律诗典范">
                </div>
                <div class="form-row">
                    <label for="type">课程形式 *</label>
                    <select id="type" name="type">
                        <option value="VIDEO" ${course.type eq 'VIDEO' or empty course.type ? 'selected' : ''}>视频微课</option>
                        <option value="AUDIO" ${course.type eq 'AUDIO' ? 'selected' : ''}>音频讲读</option>
                        <option value="TEXT" ${course.type eq 'TEXT' ? 'selected' : ''}>图文讲义</option>
                    </select>
                </div>
                <div class="form-row">
                    <label for="gradeStage">适用学段</label>
                    <select id="gradeStage" name="gradeStage">
                        <option value="">不限学段</option>
                        <c:forEach var="s" items="${stages}">
                            <option value="${s}" ${course.gradeStage eq s ? 'selected' : ''}>${s}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-row">
                    <label for="textbookEdition">教材版本</label>
                    <input type="text" id="textbookEdition" name="textbookEdition" maxlength="20" value="<c:out value='${course.textbookEdition}'/>" placeholder="部编版 / 人教版">
                </div>
                <div class="form-row">
                    <label for="difficulty">难度等级</label>
                    <select id="difficulty" name="difficulty">
                        <option value="">请选择</option>
                        <option value="入门" ${course.difficulty eq '入门' ? 'selected' : ''}>入门</option>
                        <option value="基础" ${course.difficulty eq '基础' ? 'selected' : ''}>基础</option>
                        <option value="进阶" ${course.difficulty eq '进阶' ? 'selected' : ''}>进阶</option>
                        <option value="拓展" ${course.difficulty eq '拓展' ? 'selected' : ''}>拓展</option>
                    </select>
                </div>
                <div class="form-row">
                    <label for="durationSec">课程时长（秒，上传视频后可自动识别）</label>
                    <input type="number" id="durationSec" name="durationSec" min="0" value="${course.durationSec}">
                </div>
                <div class="form-row">
                    <label for="sortNo">排序号（越小越靠前）</label>
                    <input type="number" id="sortNo" name="sortNo" value="${course.sortNo}">
                </div>
                <div class="form-row full">
                    <label for="summary">一句话简介（不超过 500 字）</label>
                    <input type="text" id="summary" name="summary" maxlength="500" value="<c:out value='${course.summary}'/>" placeholder="简要说明本课解决的学习难点与收获">
                </div>
                <div class="form-row full">
                    <label for="handout">课程讲义正文</label>
                    <textarea id="handout" name="handout" placeholder="分节撰写课程讲义，按空行分段展示给学生">${course.handout}</textarea>
                </div>
            </div>
        </div>

        <div class="form-card">
            <h3>二、课程视频 / 音频 / 封面上传</h3>
            <div class="form-grid">
                <div class="form-row full">
                    <label>课程视频文件（MP4 / WebM，最大 ${courseMaxVideoMb}80MB）</label>
                    <div class="upload-box" data-upload-box="VIDEO">
                        <input type="file" name="videoFile" id="videoFile" accept=".mp4,.webm,video/mp4,video/webm">
                        <div class="progress-bar-outer"><div class="progress-bar-inner"></div></div>
                        <div class="upload-status">
                            <c:choose>
                                <c:when test="${not empty course.videoPath}">当前已绑定视频：<a href="${ctx}${course.videoPath}" target="_blank">查看当前视频</a>（重新选择文件可替换）</c:when>
                                <c:otherwise>尚未上传视频。选择文件后将自动上传并显示进度。</c:otherwise>
                            </c:choose>
                        </div>
                        <div class="upload-preview">
                            <video id="videoPreview" controls preload="metadata" ${empty course.videoPath ? 'style="display:none"' : ''} src="${empty course.videoPath ? '' : (ctx + course.videoPath)}"></video>
                        </div>
                    </div>
                    <div class="form-help">安全限制：仅允许 MP4 / WebM 且内容头真实匹配，超限或伪装文件会被服务端拒绝并给出原因。</div>
                </div>
                <div class="form-row">
                    <label>课程音频（MP3 / WAV / M4A，最大 30MB，选填）</label>
                    <div class="upload-box" data-upload-box="AUDIO">
                        <input type="file" name="audioFile" accept=".mp3,.wav,.m4a,audio/*">
                        <div class="progress-bar-outer"><div class="progress-bar-inner"></div></div>
                        <div class="upload-status">${not empty course.audioPath ? '已绑定音频文件，可重新上传替换' : '未上传音频'}</div>
                    </div>
                </div>
                <div class="form-row">
                    <label>封面图片（JPG / PNG / WebP / GIF，最大 5MB，选填）</label>
                    <div class="upload-box" data-upload-box="COVER">
                        <input type="file" name="coverFile" accept="image/jpeg,image/png,image/webp,image/gif">
                        <div class="progress-bar-outer"><div class="progress-bar-inner"></div></div>
                        <div class="upload-status">${not empty course.coverPath ? '已设置封面，可重新上传替换' : '未上传封面（默认使用类型字卡）'}</div>
                    </div>
                </div>
            </div>
        </div>

        <div class="form-card">
            <h3>三、关联诗文（支持搜索多选）</h3>
            <div style="margin-bottom:12px">
                <c:choose>
                    <c:when test="${not empty selectedPoems}">
                        <div style="margin-bottom:10px">
                            <span style="font-size:12px;color:var(--muted);margin-right:8px">当前已选关联诗文（再次提交保存将同步更新）：</span>
                            <c:forEach var="p" items="${selectedPoems}">
                                <span class="tag-pill">${p.title} · ${p.authorName}</span>
                            </c:forEach>
                        </div>
                    </c:when>
                    <c:otherwise><p class="form-help" style="margin-bottom:8px">暂未关联诗文，可在下方勾选搜索结果关联到课程。</p></c:otherwise>
                </c:choose>
                <!-- 隐藏表单：保存全部已选诗文 id（由 JS 根据已选池合并勾选结果维护） -->
                <div id="poemHiddenInputs"></div>
                <input type="hidden" name="poemIdsCsv" id="poemIdsCsv" value="">
            </div>
            <div class="form-row" style="flex-direction:row;gap:8px;align-items:center;flex-wrap:wrap">
                <input type="text" id="poemKeywordInput" placeholder="输入篇名或名句关键字，如：登高 / 大庇天下" style="max-width:360px;padding:8px 12px;border:1px solid #ccc;border-radius:6px" value="<c:out value='${poemKeyword}'/>">
                <button type="button" class="btn btn-ghost btn-sm" id="searchPoemBtn">搜索候选诗文</button>
            </div>
            <p class="form-help" style="margin:8px 0">勾选下方篇目加入关联（不勾选则不会加入本次新选择；已保存的关联默认保留，可在已选列表移除）。</p>
            <div class="poet-pick-list">
                <c:forEach var="p" items="${candidatePoems}">
                    <label class="poet-pick-item">
                        <input type="checkbox" class="candidate-poem-cb" value="${p.id}" data-title="${p.title}">
                        <span><strong><c:out value="${p.title}"/></strong> <span style="color:#777;font-size:12px">（<c:out value="${p.dynastyName}"/> · <c:out value="${p.authorName}"/>）</span></span>
                    </label>
                </c:forEach>
            </div>
        </div>

        <div style="display:flex;gap:14px;align-items:center;flex-wrap:wrap;margin-top:20px">
            <button type="submit" class="btn btn-ghost" data-mode="draft">保存为草稿（不公开）</button>
            <button type="submit" class="btn btn-primary" data-mode="publish">提交审核并申请发布</button>
            <a class="text-link" href="${ctx}/teacher">返回教师工作台</a>
        </div>
        <div id="uploadBlockHint" style="margin-top:10px;color:#a8322d;font-size:13px"></div>
    </form>
</div>

<script>
window.COURSE_EDIT_INIT = {
    ctx: '${ctx}',
    csrf: '${_csrf}',
    existingIds: [<c:forEach var="pid" items="${selectedPoemIds}" varStatus="st">${pid}${st.last ? '' : ','}</c:forEach>],
    keepIds: '${param.keepIds}'
};
</script>
<script src="${ctx}/static/js/upload-admin.js"></script>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
