<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="kwMark" value="<mark>${fn:escapeXml(q)}</mark>"/>
<c:url var="tabPoemUrl" value="/search">
    <c:param name="q" value="${q}"/><c:param name="tab" value="poem"/>
</c:url>
<c:url var="tabCourseUrl" value="/search">
    <c:param name="q" value="${q}"/><c:param name="tab" value="course"/>
</c:url>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container" style="padding-top:28px;padding-bottom:56px;max-width:1080px">
    <nav class="breadcrumb" aria-label="面包屑" style="margin-bottom:14px">
        <a href="${ctx}/home">首页</a><span class="sep">›</span><span class="current">站内搜索</span>
    </nav>

    <div class="search-page-bar" style="position:relative;margin-bottom:18px">
        <form action="${ctx}/search" method="get" role="search" class="search-inline-form">
            <input type="search" name="q" value="<c:out value='${q}'/>" maxlength="50"
                   placeholder="输入篇名、作者或名句，如「无边落木萧萧下」" autocomplete="off"
                   data-suggest-input aria-label="搜索关键词"/>
            <input type="hidden" name="tab" value="${tab}"/>
            <button class="btn btn-primary" type="submit">检索</button>
        </form>
        <div class="suggest-dropdown" data-suggest-list role="listbox" hidden></div>
    </div>

    <div class="search-tabs" style="display:flex;gap:10px;border-bottom:1px solid var(--line);margin-bottom:20px">
        <a href="${tabPoemUrl}" class="search-tab ${tab eq 'poem' ? 'is-active' : ''}">诗文<c:if test="${not empty q}">（${totalCount}）</c:if></a>
        <a href="${tabCourseUrl}" class="search-tab ${tab eq 'course' ? 'is-active' : ''}">课程<c:if test="${not empty q}">（${courseTotal}）</c:if></a>
    </div>

    <c:if test="${tab eq 'poem'}">
        <form action="${ctx}/search" method="get" class="filter-bar" style="margin-bottom:22px">
            <input type="hidden" name="q" value="<c:out value='${q}'/>"/>
            <input type="hidden" name="tab" value="poem"/>
            <select name="dynasty" aria-label="按朝代筛选">
                <option value="">全部朝代</option>
                <c:forEach var="d" items="${dynasties}">
                    <option value="<c:out value='${d}'/>" ${d eq filterDynasty ? 'selected' : ''}><c:out value="${d}"/></option>
                </c:forEach>
            </select>
            <select name="genre" aria-label="按体裁筛选">
                <option value="">全部体裁</option>
                <c:forEach var="g" items="${genres}">
                    <option value="<c:out value='${g}'/>" ${g eq filterGenre ? 'selected' : ''}><c:out value="${g}"/></option>
                </c:forEach>
            </select>
            <select name="stage" aria-label="按学段筛选">
                <option value="">全部学段</option>
                <c:forEach var="s" items="${stages}">
                    <option value="<c:out value='${s}'/>" ${s eq filterStage ? 'selected' : ''}><c:out value="${s}"/></option>
                </c:forEach>
            </select>
            <button class="btn btn-ghost" type="submit">应用筛选</button>
            <c:if test="${not empty filterDynasty or not empty filterGenre or not empty filterStage}">
                <a class="text-link" href="${tabPoemUrl}">清除筛选</a>
            </c:if>
        </form>
    </c:if>

    <c:choose>
        <c:when test="${empty q}">
            <div class="card" style="padding:26px;margin-bottom:28px;background:var(--paper-light);border:1px solid var(--line)">
                <h2 style="margin:0 0 8px;font-size:20px">输入篇名、作者或名句开始查找</h2>
                <p style="color:var(--muted);margin:0 0 16px">支持直接粘贴一句诗精准定位篇目；也可从下面的热门搜索或热门篇目进入。</p>
                <div class="hot-words" style="margin-bottom:20px">
                    <span>热门搜索：</span>
                    <c:forEach var="k" items="${hotKeywords}">
                        <a href="<c:url value='/search'><c:param name='q' value='${k}'/></c:url>"><c:out value="${k}"/></a>
                    </c:forEach>
                </div>
                <h3 style="font-size:15px;margin-bottom:10px">大家都在读</h3>
                <div class="poem-rows">
                    <c:forEach var="hp" items="${hotPoems}">
                        <a class="poem-row" href="${ctx}/detail?id=${hp.id}">
                            <span class="row-body">
                                <span class="row-title"><strong><c:out value="${hp.title}"/></strong>
                                    <span class="meta"><c:out value="${hp.authorName}"/> · <c:out value="${hp.dynastyName}"/></span></span>
                                <span class="row-line"><c:out value="${hp.famousLine}"/></span>
                            </span>
                        </a>
                    </c:forEach>
                </div>
            </div>
        </c:when>

        <c:when test="${tab eq 'poem' and not empty poems}">
            <p style="color:var(--muted);margin-bottom:14px">与「<c:out value="${q}"/>」相关的诗文共 <strong><c:out value="${totalCount}"/></strong> 篇，按相关度排序（第 ${page} / ${totalPages} 页）</p>
            <div class="poem-rows">
                <c:forEach var="p" items="${poems}">
                    <a class="poem-row" href="${ctx}/detail?id=${p.id}">
                        <span class="scope-mark ${p.scope eq 'required' ? '' : 'extend'}">${p.scope eq 'required' ? '课' : '拓'}</span>
                        <span class="row-body">
                            <span class="row-title">
                                <strong>${fn:replace(fn:escapeXml(p.title), fn:escapeXml(q), kwMark)}</strong>
                                <span class="meta">${fn:replace(fn:escapeXml(p.authorName), fn:escapeXml(q), kwMark)} · <c:out value="${p.dynastyName}"/> · <c:out value="${p.gradeStage}"/></span>
                            </span>
                            <span class="row-line">${fn:replace(fn:escapeXml(p.famousLine), fn:escapeXml(q), kwMark)}</span>
                        </span>
                        <span class="row-arrow">精读</span>
                    </a>
                </c:forEach>
            </div>
            <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
        </c:when>

        <c:when test="${tab eq 'course' and not empty courses}">
            <p style="color:var(--muted);margin-bottom:14px">与「<c:out value="${q}"/>」相关的公开课程共 <strong><c:out value="${courseTotal}"/></strong> 门</p>
            <div class="poem-rows">
                <c:forEach var="c" items="${courses}">
                    <a class="poem-row" href="${ctx}/course/detail?id=${c.id}">
                        <span class="row-body">
                            <span class="row-title"><strong>${fn:replace(fn:escapeXml(c.title), fn:escapeXml(q), kwMark)}</strong>
                                <span class="meta"><c:out value="${c.teacherName}"/> · <c:out value="${c.typeLabel}"/> · <c:out value="${c.durationText}"/></span></span>
                            <span class="row-line">${fn:replace(fn:escapeXml(c.summary), fn:escapeXml(q), kwMark)}</span>
                        </span>
                        <span class="row-arrow">听课</span>
                    </a>
                </c:forEach>
            </div>
            <%@ include file="/WEB-INF/jsp/common/pagination.jspf" %>
        </c:when>

        <c:otherwise>
            <!-- 无结果三段式兜底：说明 + 原因提示 + 出路 -->
            <div class="card" style="padding:30px;background:var(--paper-light);border:1px solid var(--line)">
                <h2 style="font-size:20px;margin:0 0 12px">未找到与「<c:out value="${q}"/>」相关的${tab eq 'poem' ? '诗文' : '课程'}</h2>
                <p style="color:var(--muted);margin-bottom:6px">可能原因：① 是否输入了错别字或生僻异体字？② 是否只记得半句，中间有虚字差异（如“的/之”）？</p>
                <p style="color:var(--muted);margin-bottom:18px">建议尝试：只输入连续 4～8 个字的短句片段，或改搜作者名。</p>
                <div class="hot-words" style="margin-bottom:22px">
                    <span>试试热搜：</span>
                    <c:forEach var="k" items="${hotKeywords}">
                        <a href="<c:url value='/search'><c:param name='q' value='${k}'/></c:url>"><c:out value="${k}"/></a>
                    </c:forEach>
                </div>
                <h3 style="font-size:15px;margin-bottom:10px">或者看看这些热门篇目</h3>
                <ul style="margin:0 0 20px;padding-left:20px;line-height:2">
                    <c:forEach var="fp" items="${fallbackPoems}">
                        <li><a href="${ctx}/detail?id=${fp.id}">《<c:out value="${fp.title}"/>》 <c:out value="${fp.authorName}"/></a> — <c:out value="${fp.famousLine}"/></li>
                    </c:forEach>
                </ul>
                <div style="display:flex;gap:14px;flex-wrap:wrap">
                    <a class="btn btn-primary" href="${ctx}/required">按学段与课本浏览</a>
                    <a class="btn btn-ghost" href="${ctx}/library">按主题标签与朝代浏览</a>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
