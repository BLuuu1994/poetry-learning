<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="loginUrl" value="/login">
    <c:param name="redirect" value="${ctx}/detail?id=${poem.id}"/>
</c:url>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container">
    <div class="page-head" style="padding-bottom:22px;border-bottom:0">
        <nav class="breadcrumb" aria-label="面包屑" style="margin-bottom:0">
            <a href="${ctx}/home">首页</a><span class="sep">›</span>
            <a href="${ctx}/${poem.scope}"><c:out value="${poem.scopeLabel}"/></a><span class="sep">›</span>
            <span class="current"><c:out value="${poem.title}"/></span>
        </nav>
    </div>

    <div class="detail-layout">
        <article>
            <header class="poem-head">
                <h1 id="detailTitle"><c:out value="${poem.title}"/></h1>
                <p class="poem-meta">
                    <span><c:out value="${poem.authorName}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${poem.dynastyName}"/></span>
                    <span class="meta-dot">·</span><span><c:out value="${poem.genreName}"/></span>
                    <c:if test="${not empty poem.gradeStage}">
                        <span class="meta-dot">·</span><span><c:out value="${poem.gradeStage}"/></span>
                    </c:if>
                    <c:if test="${not empty poem.textbookVolume}">
                        <span class="meta-dot">·</span><span><c:out value="${poem.textbookEdition}"/> <c:out value="${poem.textbookVolume}"/></span>
                    </c:if>
                </p>
                <div class="poem-tags">
                    <span class="tag ${poem.scope eq 'required' ? 'tag-accent' : 'tag-teal'}"><c:out value="${poem.scopeLabel}"/></span>
                    <c:if test="${not empty poem.gradeStage}"><span class="tag"><c:out value="${poem.gradeStage}"/></span></c:if>
                    <c:if test="${not empty poem.genreName}"><span class="tag"><c:out value="${poem.genreName}"/></span></c:if>
                    <c:forEach var="t" items="${tags}">
                        <span class="tag"><c:out value="${t}"/></span>
                    </c:forEach>
                </div>
            </header>

            <div class="poem-sheet" id="poemSheet" data-poem-id="${poem.id}" data-line-count="${lineCount}" data-logged="${loggedIn}">
                <div class="sheet-tools">
                    <span>点击任一句，查看对应注释与译文</span>
                    <button class="toggle-note" id="toggleNote" type="button" aria-pressed="true">
                        <span class="switch" aria-hidden="true"></span>
                        注释与译文
                    </button>
                </div>

                <c:choose>
                    <c:when test="${not empty lines}">
                        <ol class="line-list" id="lineList">
                            <c:forEach var="l" items="${lines}" varStatus="st">
                                <li class="line-item" data-index="${st.index}" tabindex="0">
                                    <span class="line-text"><c:out value="${l.lineText}"/></span>
                                    <span class="line-side">
                                        <c:if test="${not empty l.note}">
                                            <span class="line-note"><b>注</b><c:out value="${l.note}"/></span>
                                        </c:if>
                                        <c:if test="${not empty l.trans}">
                                            <span class="line-trans"><b>译</b><c:out value="${l.trans}"/></span>
                                        </c:if>
                                    </span>
                                </li>
                            </c:forEach>
                        </ol>
                    </c:when>
                    <c:otherwise>
                        <div class="prose"><p><c:out value="${poem.content}"/></p></div>
                    </c:otherwise>
                </c:choose>

                <p class="sheet-hint" id="sheetHintBottom">原文与注释逐句对照 · 点击句子可高亮</p>
            </div>

            <c:if test="${not empty poem.appreciation}">
                <section class="prose-block">
                    <h2>赏析</h2>
                    <div class="prose"><p><c:out value="${poem.appreciation}"/></p></div>
                </section>
            </c:if>

            <c:if test="${not empty poem.authorIntro}">
                <section class="prose-block">
                    <h2>作者介绍</h2>
                    <div class="prose"><p><c:out value="${poem.authorIntro}"/></p></div>
                </section>
            </c:if>

            <c:if test="${not empty poem.background}">
                <section class="story-card">
                    <div class="story-label">历史故事 · 文学常识 · 创作背景</div>
                    <div class="prose"><p><c:out value="${poem.background}"/></p></div>
                </section>
            </c:if>

            <c:if test="${not empty related}">
                <section class="related-block">
                    <h3>相关阅读</h3>
                    <div class="poem-rows">
                        <c:forEach var="r" items="${related}">
                            <a class="poem-row" href="${ctx}/detail?id=${r.id}">
                                <c:choose>
                                    <c:when test="${r.scope eq 'required'}"><span class="scope-mark" aria-hidden="true">课</span></c:when>
                                    <c:otherwise><span class="scope-mark extend" aria-hidden="true">拓</span></c:otherwise>
                                </c:choose>
                                <span class="row-body">
                                    <span class="row-title">
                                        <strong><c:out value="${r.title}"/></strong>
                                        <span class="meta"><c:out value="${r.authorName}"/> · <c:out value="${r.dynastyName}"/> · <c:out value="${r.genreName}"/></span>
                                    </span>
                                    <span class="row-line"><c:out value="${r.famousLine}"/></span>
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

        <aside class="detail-aside" aria-label="学习工具">
            <div class="tool-card">
                <h3>本篇进度 <span class="tag ${poem.scope eq 'required' ? 'tag-accent' : 'tag-teal'}"><c:out value="${poem.scopeLabel}"/></span></h3>
                <div class="progress-track"><div class="progress-fill" id="detailProgressFill" style="width: ${progress}%"></div></div>
                <div class="progress-text">
                    <span>已学 <strong id="detailProgressText">${progress}%</strong></span>
                    <span>${not empty learningRecord ? '已开始学习' : '尚未开始'}</span>
                </div>
            </div>

            <div class="tool-card">
                <h3>学习工具</h3>
                <div class="tool-list">
                    <c:choose>
                        <c:when test="${loggedIn}">
                            <form action="${ctx}/favorite" method="post" style="margin:0">
                            <input type="hidden" name="_csrf" value="${_csrf}"/>
                                <input type="hidden" name="targetType" value="POEM">
                                <input type="hidden" name="targetId" value="${poem.id}">
                                <input type="hidden" name="redirect" value="${ctx}/detail?id=${poem.id}">
                                <button class="tool-btn ${favorite ? 'is-fav' : ''}" type="submit" style="width:100%">
                                    <svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 20s-7-4.35-7-10a4 4 0 0 1 7-2.65A4 4 0 0 1 19 10c0 5.65-7 10-7 10Z"/></svg>
                                    <span>${favorite ? '已收藏' : '加入收藏'}</span>
                                </button>
                            </form>
                        </c:when>
                        <c:otherwise>
                            <a class="tool-btn" href="${loginUrl}">
                                <svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 20s-7-4.35-7-10a4 4 0 0 1 7-2.65A4 4 0 0 1 19 10c0 5.65-7 10-7 10Z"/></svg>
                                <span>加入收藏</span>
                            </a>
                        </c:otherwise>
                    </c:choose>

                    <button class="tool-btn" id="readAloudBtn" type="button">
                        <svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 10v4h3l4 3V7l-4 3H5Z"/><path d="M16 9a4 4 0 0 1 0 6"/></svg>
                        <span>朗读全文</span>
                        <span class="tool-hint">浏览器朗读</span>
                    </button>
                    <a class="tool-btn" href="${ctx}/exam?poemId=${poem.id}">
                        <svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 4h14v16H5z"/><path d="M9 9h6M9 13h6M9 17h3"/></svg>
                        <span>课后练习</span>
                    </a>
                    <a class="tool-btn" href="${ctx}/mine">
                        <svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 5h14v14H5z"/><path d="M8 9h8M8 13h8M8 17h5"/></svg>
                        <span>我的笔记</span>
                    </a>
                </div>

                <c:choose>
                    <c:when test="${loggedIn}">
                        <form class="note-writer" action="${ctx}/note" method="post">
                            <input type="hidden" name="_csrf" value="${_csrf}"/>
                            <input type="hidden" name="poemId" value="${poem.id}">
                            <input type="hidden" name="redirect" value="${ctx}/detail?id=${poem.id}">
                            <label for="noteContent">为这一篇写一条笔记</label>
                            <textarea id="noteContent" name="content" maxlength="2000" placeholder="写下你的理解，不超过 2000 字"></textarea>
                            <label style="font-weight:normal;font-size:12px;display:flex;align-items:center;gap:6px;margin:6px 0">
                                <input type="checkbox" name="isPublic" value="1" style="width:auto"> 公开分享这条笔记（经管理员审核通过后展示）
                            </label>
                            <button class="btn btn-primary" type="submit">保存笔记</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <div class="note-writer">
                            <a class="text-link" href="${loginUrl}">登录后写笔记、记进度</a>
                        </div>
                    </c:otherwise>
                </c:choose>
                <c:if test="${not empty publicNotes}">
                    <div style="margin-top:18px">
                        <h4 style="font-size:14px;margin-bottom:8px">学友公开笔记（已通过审核）</h4>
                        <ul class="comment-list">
                            <c:forEach var="pn" items="${publicNotes}">
                                <li class="comment-item">
                                    <div class="comment-meta"><c:out value="${pn.userName}"/> 分享<c:if test="${not empty pn.quote}"> · 引用「<c:out value="${pn.quote}"/>」</c:if></div>
                                    <div><c:out value="${pn.content}"/></div>
                                </li>
                            </c:forEach>
                        </ul>
                    </div>
                </c:if>
            </div>

            <c:if test="${not empty relatedCourses}">
                <div class="tool-card">
                    <h3>配套课程</h3>
                    <c:forEach var="c" items="${relatedCourses}" varStatus="st">
                        <c:if test="${st.first}">
                            <a class="course-mini-card" href="${ctx}/course/detail?id=${c.id}" style="margin-bottom:14px">
                                <span class="course-cover accent" aria-hidden="true"><c:out value="${c.coverChar}"/></span>
                                <span>
                                    <span class="cm-title" style="display:block"><c:out value="${c.title}"/></span>
                                    <span class="cm-meta"><c:out value="${c.teacherName}"/> · <c:out value="${c.typeLabel}"/> · <c:out value="${c.durationText}"/></span>
                                </span>
                            </a>
                        </c:if>
                    </c:forEach>
                    <a class="text-link" href="${ctx}/course">查看全部课程</a>
                </div>
            </c:if>
        </aside>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
