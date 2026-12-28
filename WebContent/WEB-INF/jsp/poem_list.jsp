<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span><span class="current"><c:out value="${listHeading}"/></span>
        </nav>
        <h1><c:out value="${listHeading}"/></h1>
        <p class="sub"><c:out value="${listSub}"/></p>
    </div>
</div>

<div class="container">
    <div class="library-toolbar">
        <span class="toolbar-title"><c:out value="${listLabel}"/></span>
        <form class="library-search-mini" action="${ctx}${listPath}" method="get">
            <input type="hidden" name="dynasty" value="<c:out value='${filterDynasty}'/>">
            <input type="hidden" name="genre" value="<c:out value='${filterGenre}'/>">
            <input type="hidden" name="stage" value="<c:out value='${filterStage}'/>">
            <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M16.5 16.5 21 21"/></svg>
            <input type="search" name="keyword" value="<c:out value='${filterKeyword}'/>" placeholder="在结果中搜篇名、作者或名句" aria-label="搜索">
        </form>
    </div>

    <div class="library-layout">
        <aside class="filter-panel" aria-label="筛选">
            <div class="filter-group">
                <h3>课内课本</h3>
                <form class="book-filter-form" action="${ctx}/required" method="get">
                    <input type="hidden" name="dynasty" value="<c:out value='${filterDynasty}'/>">
                    <input type="hidden" name="genre" value="<c:out value='${filterGenre}'/>">
                    <input type="hidden" name="stage" value="<c:out value='${filterStage}'/>">
                    <input type="hidden" name="keyword" value="<c:out value='${filterKeyword}'/>">
                    <select class="book-select" name="book" onchange="this.form.submit()" aria-label="选择课内课本">
                        <option value="">全部课内（按课本浏览）</option>
                        <c:forEach var="bk" items="${books}">
                            <option value="<c:out value='${bk.volume}'/>" ${filterBook eq bk.volume ? 'selected' : ''}><c:out value="${bk.stage}"/> · <c:out value="${bk.volume}"/></option>
                        </c:forEach>
                    </select>
                </form>
                <p class="filter-hint">选择课本，只看对应册次的课内诗词</p>
            </div>

            <div class="filter-group">
                <h3>朝代</h3>
                <div>
                    <c:forEach var="d" items="${dynasties}">
                        <c:choose>
                            <c:when test="${filterDynasty eq d}">
                                <c:url var="u" value="${listPath}">
                                    <c:param name="genre" value="${filterGenre}"/>
                                    <c:param name="stage" value="${filterStage}"/>
                                    <c:param name="book" value="${filterBook}"/>
                                    <c:param name="keyword" value="${filterKeyword}"/>
                                </c:url>
                                <a class="filter-opt is-active" href="${u}">
                                    <span><c:out value="${d}"/></span>
                                    <span class="n">${empty dynastyCounts[d] ? 0 : dynastyCounts[d]}</span>
                                </a>
                            </c:when>
                            <c:otherwise>
                                <c:url var="u" value="${listPath}">
                                    <c:param name="dynasty" value="${d}"/>
                                    <c:param name="genre" value="${filterGenre}"/>
                                    <c:param name="stage" value="${filterStage}"/>
                                    <c:param name="book" value="${filterBook}"/>
                                    <c:param name="keyword" value="${filterKeyword}"/>
                                </c:url>
                                <a class="filter-opt" href="${u}">
                                    <span><c:out value="${d}"/></span>
                                    <span class="n">${empty dynastyCounts[d] ? 0 : dynastyCounts[d]}</span>
                                </a>
                            </c:otherwise>
                        </c:choose>
                    </c:forEach>
                </div>
            </div>

            <div class="filter-group">
                <h3>体裁</h3>
                <div>
                    <c:forEach var="g" items="${genres}">
                        <c:choose>
                            <c:when test="${filterGenre eq g}">
                                <c:url var="u" value="${listPath}">
                                    <c:param name="dynasty" value="${filterDynasty}"/>
                                    <c:param name="stage" value="${filterStage}"/>
                                    <c:param name="book" value="${filterBook}"/>
                                    <c:param name="keyword" value="${filterKeyword}"/>
                                </c:url>
                                <a class="filter-opt is-active" href="${u}">
                                    <span><c:out value="${g}"/></span>
                                    <span class="n">${empty genreCounts[g] ? 0 : genreCounts[g]}</span>
                                </a>
                            </c:when>
                            <c:otherwise>
                                <c:url var="u" value="${listPath}">
                                    <c:param name="dynasty" value="${filterDynasty}"/>
                                    <c:param name="genre" value="${g}"/>
                                    <c:param name="stage" value="${filterStage}"/>
                                    <c:param name="book" value="${filterBook}"/>
                                    <c:param name="keyword" value="${filterKeyword}"/>
                                </c:url>
                                <a class="filter-opt" href="${u}">
                                    <span><c:out value="${g}"/></span>
                                    <span class="n">${empty genreCounts[g] ? 0 : genreCounts[g]}</span>
                                </a>
                            </c:otherwise>
                        </c:choose>
                    </c:forEach>
                </div>
            </div>

            <div class="filter-group">
                <h3>学段</h3>
                <div>
                    <c:forEach var="s" items="${stages}">
                        <c:choose>
                            <c:when test="${filterStage eq s}">
                                <c:url var="u" value="${listPath}">
                                    <c:param name="dynasty" value="${filterDynasty}"/>
                                    <c:param name="genre" value="${filterGenre}"/>
                                    <c:param name="book" value="${filterBook}"/>
                                    <c:param name="keyword" value="${filterKeyword}"/>
                                </c:url>
                                <a class="filter-opt is-active" href="${u}">
                                    <span><c:out value="${s}"/></span>
                                    <span class="n">${empty stageCounts[s] ? 0 : stageCounts[s]}</span>
                                </a>
                            </c:when>
                            <c:otherwise>
                                <c:url var="u" value="${listPath}">
                                    <c:param name="dynasty" value="${filterDynasty}"/>
                                    <c:param name="genre" value="${filterGenre}"/>
                                    <c:param name="stage" value="${s}"/>
                                    <c:param name="book" value="${filterBook}"/>
                                    <c:param name="keyword" value="${filterKeyword}"/>
                                </c:url>
                                <a class="filter-opt" href="${u}">
                                    <span><c:out value="${s}"/></span>
                                    <span class="n">${empty stageCounts[s] ? 0 : stageCounts[s]}</span>
                                </a>
                            </c:otherwise>
                        </c:choose>
                    </c:forEach>
                </div>
            </div>

            <a class="filter-reset" href="${ctx}${listPath}">清空全部筛选</a>
        </aside>

        <div>
            <div class="active-filters">
                <c:if test="${not empty filterBook}">
                    <c:url var="removeUrl" value="${listPath}">
                        <c:param name="dynasty" value="${filterDynasty}"/>
                        <c:param name="genre" value="${filterGenre}"/>
                        <c:param name="stage" value="${filterStage}"/>
                        <c:param name="book" value="${filterBook}"/>
                        <c:param name="keyword" value="${filterKeyword}"/>
                    </c:url>
                    <span class="filter-chip">课本：<c:out value="${filterBook}"/><a href="${removeUrl}" aria-label="移除课本筛选">×</a></span>
                </c:if>
                <c:if test="${not empty filterDynasty}">
                    <c:url var="removeUrl" value="${listPath}">
                        <c:param name="genre" value="${filterGenre}"/>
                        <c:param name="stage" value="${filterStage}"/>
                        <c:param name="book" value="${filterBook}"/>
                        <c:param name="keyword" value="${filterKeyword}"/>
                    </c:url>
                    <span class="filter-chip"><c:out value="${filterDynasty}"/><a href="${removeUrl}" aria-label="移除朝代筛选">×</a></span>
                </c:if>
                <c:if test="${not empty filterGenre}">
                    <c:url var="removeUrl" value="${listPath}">
                        <c:param name="dynasty" value="${filterDynasty}"/>
                        <c:param name="stage" value="${filterStage}"/>
                        <c:param name="book" value="${filterBook}"/>
                        <c:param name="keyword" value="${filterKeyword}"/>
                    </c:url>
                    <span class="filter-chip"><c:out value="${filterGenre}"/><a href="${removeUrl}" aria-label="移除体裁筛选">×</a></span>
                </c:if>
                <c:if test="${not empty filterStage}">
                    <c:url var="removeUrl" value="${listPath}">
                        <c:param name="dynasty" value="${filterDynasty}"/>
                        <c:param name="genre" value="${filterGenre}"/>
                        <c:param name="book" value="${filterBook}"/>
                        <c:param name="keyword" value="${filterKeyword}"/>
                    </c:url>
                    <span class="filter-chip"><c:out value="${filterStage}"/><a href="${removeUrl}" aria-label="移除学段筛选">×</a></span>
                </c:if>
                <c:if test="${not empty filterKeyword}">
                    <c:url var="removeUrl" value="${listPath}">
                        <c:param name="dynasty" value="${filterDynasty}"/>
                        <c:param name="genre" value="${filterGenre}"/>
                        <c:param name="stage" value="${filterStage}"/>
                        <c:param name="book" value="${filterBook}"/>
                    </c:url>
                    <span class="filter-chip">「<c:out value="${filterKeyword}"/>」<a href="${removeUrl}" aria-label="移除关键词">×</a></span>
                </c:if>
            </div>

            <div class="result-meta">
                <span>共 ${totalCount} 篇</span>
                <span>第 ${page} / ${totalPages} 页 · 按朝代与教材顺序排列</span>
            </div>

            <c:choose>
                <c:when test="${empty poems}">
                    <div class="empty">
                        <span class="empty-mark" aria-hidden="true">无</span>
                        <p>没有找到符合条件的篇目。换个关键词，或清空筛选再试一次。</p>
                        <a class="text-link" href="${ctx}${listPath}">清空筛选</a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="poem-rows library">
                        <c:forEach var="p" items="${poems}">
                            <a class="poem-row" href="${ctx}/detail?id=${p.id}">
                                <c:choose>
                                    <c:when test="${p.scope eq 'required'}"><span class="scope-mark" aria-hidden="true">课</span></c:when>
                                    <c:otherwise><span class="scope-mark extend" aria-hidden="true">拓</span></c:otherwise>
                                </c:choose>
                                <span class="row-body">
                                    <span class="row-title">
                                        <strong><c:out value="${p.title}"/></strong>
                                        <span class="meta"><c:out value="${p.authorName}"/> · <c:out value="${p.dynastyName}"/> · <c:out value="${p.genreName}"/><c:if test="${not empty p.textbookVolume}"> · <c:out value="${p.textbookEdition}"/> <c:out value="${p.textbookVolume}"/></c:if></span>
                                    </span>
                                    <span class="row-line"><c:out value="${p.famousLine}"/></span>
                                </span>
                                <span class="row-arrow">精读
                                    <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                </span>
                            </a>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>

            <c:if test="${totalPages > 1}">
                <nav class="pagination" aria-label="分页">
                    <c:choose>
                        <c:when test="${page > 1}">
                            <c:url var="prevUrl" value="${listPath}">
                                <c:param name="dynasty" value="${filterDynasty}"/>
                                <c:param name="genre" value="${filterGenre}"/>
                                <c:param name="stage" value="${filterStage}"/>
                                <c:param name="book" value="${filterBook}"/>
                                <c:param name="keyword" value="${filterKeyword}"/>
                                <c:param name="page" value="${page - 1}"/>
                            </c:url>
                            <a class="page-link" href="${prevUrl}">← 上一页</a>
                        </c:when>
                        <c:otherwise>
                            <span class="page-link is-disabled">← 上一页</span>
                        </c:otherwise>
                    </c:choose>

                    <span class="page-info">第 ${page} / ${totalPages} 页</span>

                    <c:choose>
                        <c:when test="${page < totalPages}">
                            <c:url var="nextUrl" value="${listPath}">
                                <c:param name="dynasty" value="${filterDynasty}"/>
                                <c:param name="genre" value="${filterGenre}"/>
                                <c:param name="stage" value="${filterStage}"/>
                                <c:param name="book" value="${filterBook}"/>
                                <c:param name="keyword" value="${filterKeyword}"/>
                                <c:param name="page" value="${page + 1}"/>
                            </c:url>
                            <a class="page-link" href="${nextUrl}">下一页 →</a>
                        </c:when>
                        <c:otherwise>
                            <span class="page-link is-disabled">下一页 →</span>
                        </c:otherwise>
                    </c:choose>
                </nav>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
