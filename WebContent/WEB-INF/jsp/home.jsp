<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<section class="portal">
    <div class="container portal-grid">
        <div class="portal-copy">
            <h1 id="homeTitle">读一首古诗，<br>知其<span class="accent">所以然</span>。</h1>
            <p class="portal-sub">先秦至南北朝的古典诗歌学习站。首页只做一件事：帮你找到要去的专区。</p>
            <div class="home-search-wrap" style="position:relative">
                <form class="search-large" action="${ctx}/search" method="get" role="search">
                    <input type="search" name="q" maxlength="50" placeholder="搜篇名、作者或名句，如「无边落木萧萧下」" autocomplete="off" data-suggest-input aria-label="搜索诗文">
                    <button type="submit" aria-label="开始检索">
                        检索
                        <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                    </button>
                </form>
                <div class="suggest-dropdown" data-suggest-list role="listbox" hidden></div>
            </div>
            <div class="hot-words">
                <span>热门</span>
                <c:forEach var="k" items="${hotKeywords}">
                    <a href="<c:url value='/search'><c:param name='q' value='${k}'/></c:url>"><c:out value="${k}"/></a>
                </c:forEach>
            </div>
        </div>

        <aside class="daily-poem" aria-label="今日一诗">
            <c:if test="${not empty dailyPoem}">
                <span class="volume">今日一诗</span>
                <h2><a href="${ctx}/detail?id=${dailyPoem.id}"><c:out value="${dailyPoem.title}"/></a></h2>
                <p class="daily-line"><c:out value="${dailyPoem.famousLine}"/></p>
                <p class="daily-meta"><c:out value="${dailyPoem.dynastyName}"/> · <c:out value="${dailyPoem.gradeStage}"/> · <c:out value="${dailyPoem.scopeLabel}"/></p>
                <a class="text-link" href="${ctx}/detail?id=${dailyPoem.id}">
                    查看逐句讲解
                    <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                </a>
            </c:if>
            <span class="seal" aria-hidden="true">詩</span>
        </aside>
    </div>
</section>

<div class="section portal-index-section">
    <div class="container">
        <header class="index-head">
            <span class="volume">卷目</span>
            <h2>六个专区，各专一事</h2>
        </header>
        <div class="portal-index">
            <a class="index-item" href="${ctx}/library">
                <span class="index-no">卷一</span>
                <span class="index-main"><strong>诗文库</strong><em>全部篇目，按朝代、体裁、学段筛选与检索</em></span>
                <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
            </a>
            <a class="index-item" href="${ctx}/required">
                <span class="index-no">卷二</span>
                <span class="index-main"><strong>课内必学</strong><em>新课标与部编版教材篇目，按小学、初中、高中同步</em></span>
                <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
            </a>
            <a class="index-item" href="${ctx}/extend">
                <span class="index-no">卷三</span>
                <span class="index-main"><strong>课外拓展</strong><em>诗经、楚辞、汉乐府、南北朝民歌与文人五言</em></span>
                <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
            </a>
            <a class="index-item" href="${ctx}/course">
                <span class="index-no">卷四</span>
                <span class="index-main"><strong>课程中心</strong><em>视频精讲、音频赏析与图文讲义</em></span>
                <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
            </a>
            <a class="index-item" href="${ctx}/exam">
                <span class="index-no">卷五</span>
                <span class="index-main"><strong>练习</strong><em>课后练习、即时判分与错题巩固</em></span>
                <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
            </a>
            <a class="index-item" href="${ctx}/mine">
                <span class="index-no">卷六</span>
                <span class="index-main"><strong>我的学习</strong><em>学习进度、笔记、错题本与收藏</em></span>
                <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
            </a>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
