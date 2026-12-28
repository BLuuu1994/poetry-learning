<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <nav class="breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">首页</a><span class="sep">›</span><span class="current">我的学习</span>
        </nav>
        <h1>我的学习</h1>
        <p class="sub">学习进度、背诵目标、错题重练、教师批阅与收藏，一处收拢。</p>
    </div>
</div>

<div class="container" style="padding-top:30px">
    <div class="mine-stats">
        <div class="stat"><div class="num">${learnedPoemCount}<small>篇</small></div><div class="label">已学诗文</div></div>
        <div class="stat"><div class="num">${learnedHours}<small>小时</small></div><div class="label">累计学习</div></div>
        <div class="stat"><div class="num">${wrongCount}<small>题</small></div><div class="label">待攻克错题</div></div>
        <div class="stat"><div class="num">${doingPlanCount}<small>项</small></div><div class="label">进行中背诵目标</div></div>
    </div>

    <!-- 学习打卡热力图（近 12 周） -->
    <div class="heatmap-card">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px">
            <h3 style="margin:0;font-size:16px">学习热力打卡 · 近 12 周</h3>
            <span style="font-size:12px;color:var(--muted)">颜色越深代表当天学习互动越活跃</span>
        </div>
        <div class="heatmap-grid" aria-label="近 12 周每日学习活跃热力图">
            <c:forEach var="cell" items="${heatmap}">
                <span class="hm-cell lv${cell.level}" title="<c:out value='${cell.label}'/>"></span>
            </c:forEach>
        </div>
        <div class="streak-badges">
            <span>连续学习 <strong>${currentStreak}</strong> 天</span>
            <span>累计活跃 <strong>${activeDays}</strong> 天</span>
            <span>错题累计 <strong>${totalWrongAttempts}</strong> 题次 · 已攻克 <strong>${conqueredWrong}</strong> 题</span>
            <c:if test="${wrongCount > 0}">
                <a class="btn btn-primary btn-sm" href="${ctx}/exam?mode=wrong" style="margin-left:auto">一键错题重练（${wrongCount} 题）</a>
            </c:if>
        </div>
    </div>

    <div class="mine-tabs" role="tablist" aria-label="学习记录" style="flex-wrap:wrap">
        <button class="mine-tab is-active" role="tab" data-panel="progress" aria-selected="true">学习进度</button>
        <button class="mine-tab" role="tab" data-panel="wrong" aria-selected="false">错题本（${wrongCount}）</button>
        <button class="mine-tab" role="tab" data-panel="plans" aria-selected="false">背诵计划（${doingPlanCount}）</button>
        <button class="mine-tab" role="tab" data-panel="grades" aria-selected="false">成绩与批阅</button>
        <button class="mine-tab" role="tab" data-panel="notes" aria-selected="false">我的笔记</button>
        <button class="mine-tab" role="tab" data-panel="fav" aria-selected="false">我的收藏</button>
    </div>

    <div class="mine-panel is-active" id="panel-progress">
        <c:choose>
            <c:when test="${empty records}">
                <p class="empty-inline">还没有学习记录。去 <a href="${ctx}/required" style="color:var(--accent)">课内必学</a> 读一首诗吧。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="r" items="${records}">
                    <div class="study-row">
                        <div>
                            <div class="sr-title"><c:out value="${r.targetTitle}"/></div>
                            <div class="sr-meta">
                                <c:out value="${r.targetMeta}"/>
                                · 上次学习 <fmt:formatDate value="${r.updatedAt}" pattern="MM-dd HH:mm"/>
                            </div>
                        </div>
                        <div class="bar-wrap">
                            <div class="bar"><i style="width: ${r.progressInt}%"></i></div>
                            <div class="bar-label">${r.progressInt}%</div>
                        </div>
                        <c:choose>
                            <c:when test="${r.targetType eq 'POEM'}">
                                <a class="resume" href="${ctx}/detail?id=${r.targetId}">继续学习</a>
                            </c:when>
                            <c:otherwise>
                                <a class="resume" href="${ctx}/course/detail?id=${r.targetId}">继续学习</a>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-wrong">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;flex-wrap:wrap;gap:8px">
            <span style="font-size:13px;color:var(--muted)">仅展示「最近一次作答仍答错」的客观题（每题最多取前 50 道），重练答对后自动移出。</span>
            <c:if test="${not empty wrongs}">
                <a class="btn btn-primary btn-sm" href="${ctx}/exam?mode=wrong">错题重练全部</a>
            </c:if>
        </div>
        <c:choose>
            <c:when test="${empty wrongs}">
                <p class="empty-inline">当前没有待攻克的错题！去 <a href="${ctx}/exam" style="color:var(--accent)">做一套练习</a> 检验一下，或去 <a href="${ctx}/exam?mode=wrong" style="color:var(--accent)">错题重练页</a> 查看。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="w" items="${wrongs}">
                    <div class="study-row">
                        <div>
                            <div class="sr-title"><c:out value="${w.stem}"/></div>
                            <div class="sr-meta">
                                <c:if test="${not empty w.poemTitle}">《<c:out value="${w.poemTitle}"/>》 · </c:if>
                                你的作答：<c:out value="${empty w.userAnswer ? '未作答' : w.userAnswer}"/>
                                · <fmt:formatDate value="${w.createdAt}" pattern="MM-dd HH:mm"/>
                            </div>
                        </div>
                        <div class="bar-wrap">
                            <div class="bar-label plan-soon">待订正</div>
                        </div>
                        <a class="resume" href="${ctx}/exam?mode=wrong&questionId=${w.questionId}">重做本题</a>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-plans">
        <div class="form-card" style="margin-bottom:18px">
            <h3>新建背诵目标</h3>
            <form action="${ctx}/plan" method="post" style="display:flex;flex-wrap:wrap;gap:10px;align-items:center">
                <input type="hidden" name="_csrf" value="${_csrf}"/>
                <input type="hidden" name="action" value="add"/>
                <input type="hidden" name="redirect" value="/mine#plans"/>
                <label style="font-size:13px">篇目 ID</label>
                <input type="number" name="poemId" min="1" required placeholder="输入诗文 ID" style="width:140px;padding:7px 10px;border:1px solid var(--line-strong);border-radius:5px"/>
                <label style="font-size:13px">截止日期</label>
                <input type="date" name="targetDate" value="${defaultPlanDate}" required style="padding:6px 10px;border:1px solid var(--line-strong);border-radius:5px"/>
                <button class="btn btn-primary btn-sm" type="submit">添加背诵目标</button>
                <span class="form-help">也可在任意诗文详情页点「添加」直接带入篇目；进行中最多 50 项。</span>
            </form>
            <p class="form-help" style="margin-top:8px">不知道篇目 ID？到 <a href="${ctx}/required" style="color:var(--accent)">课内必学</a> 或 <a href="${ctx}/search" style="color:var(--accent)">搜索篇目</a> 找到诗文详情页添加更方便。</p>
        </div>

        <c:choose>
            <c:when test="${empty plans}">
                <p class="empty-inline">还没有背诵目标，给即将要默写的篇目定一个截止日期吧。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="p" items="${plans}">
                    <div class="plan-card">
                        <div>
                            <div style="font-size:15px;font-weight:600">
                                <a href="${ctx}/detail?id=${p.poemId}">《<c:out value="${p.poemTitle}"/>》</a>
                                <span style="font-weight:400;font-size:12px;color:var(--muted);margin-left:6px"><c:out value="${p.poemAuthor}"/></span>
                            </div>
                            <div style="font-size:12px;color:var(--muted);margin-top:4px">目标完成：${p.targetDateText}</div>
                        </div>
                        <div style="display:flex;align-items:center;gap:12px">
                            <span class="${p.deadlineCss}">${p.deadlineLabel}</span>
                            <c:choose>
                                <c:when test="${not p.done}">
                                    <form action="${ctx}/plan" method="post" style="margin:0">
                                        <input type="hidden" name="_csrf" value="${_csrf}"/>
                                        <input type="hidden" name="action" value="done"/>
                                        <input type="hidden" name="planId" value="${p.id}"/>
                                        <input type="hidden" name="redirect" value="/mine#plans"/>
                                        <button class="btn btn-primary btn-sm" type="submit">标记已背熟</button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <form action="${ctx}/plan" method="post" style="margin:0">
                                        <input type="hidden" name="_csrf" value="${_csrf}"/>
                                        <input type="hidden" name="action" value="reopen"/>
                                        <input type="hidden" name="planId" value="${p.id}"/>
                                        <input type="hidden" name="redirect" value="/mine#plans"/>
                                        <button class="btn btn-ghost btn-sm" type="submit">重新复习</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-grades">
        <h3 style="font-size:16px;margin:4px 0 12px">简答题教师批阅（${userEssays.size()}）</h3>
        <c:choose>
            <c:when test="${empty userEssays}">
                <p class="empty-inline" style="margin-bottom:24px">还没有提交过简答题作答。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="e" items="${userEssays}">
                    <div class="form-card" style="padding:16px 20px">
                        <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;margin-bottom:6px">
                            <span style="font-size:12px;color:var(--muted)">
                                <c:if test="${not empty e.poemTitle}">《<c:out value="${e.poemTitle}"/>》 · </c:if>
                                <fmt:formatDate value="${e.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                            </span>
                            <c:choose>
                                <c:when test="${not empty e.essayScore}">
                                    <span class="status pub">教师评分：${e.essayScore} / 20</span>
                                </c:when>
                                <c:otherwise><span class="status pending">待教师批阅</span></c:otherwise>
                            </c:choose>
                        </div>
                        <div style="font-weight:600;margin:4px 0"><c:out value="${e.stem}"/></div>
                        <div class="essay-answer-box" style="font-size:13px"><b>我的作答：</b><c:out value="${empty e.userAnswer ? '（未作答）' : e.userAnswer}"/></div>
                        <c:if test="${not empty e.essayScore}">
                            <p style="margin:8px 0 0;font-size:13px;color:var(--teal)"><b>教师评语：</b><c:out value="${empty e.teacherComment ? '老师已打分，继续加油！' : e.teacherComment}"/></p>
                        </c:if>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>

        <h3 style="font-size:16px;margin:22px 0 12px">最近交卷批次</h3>
        <c:choose>
            <c:when test="${empty paperSummaries}">
                <p class="empty-inline">还没有交卷记录。</p>
            </c:when>
            <c:otherwise>
                <div class="poem-rows">
                    <c:forEach var="m" items="${paperSummaries}">
                        <div class="study-row">
                            <div>
                                <div class="sr-title">批次 <c:out value="${m.paperNo}"/></div>
                                <div class="sr-meta">交卷时间 <fmt:formatDate value="${m.lastAt}" pattern="yyyy-MM-dd HH:mm"/> · 用时 ${m.totalSeconds} 秒</div>
                            </div>
                            <span style="font-size:13px;color:var(--ink-soft)">客观题对 ${m.rightCnt} / ${m.objCnt} · 简答 ${m.essayCnt} 题</span>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-notes">
        <c:choose>
            <c:when test="${empty notes}">
                <p class="empty-inline">还没有笔记。在诗文详情页可以随手记下你的理解。</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="n" items="${notes}">
                    <div class="note-row">
                        <c:if test="${not empty n.quote}">
                            <div class="n-quote"><c:out value="${n.quote}"/></div>
                        </c:if>
                        <div class="n-body"><c:out value="${n.content}"/></div>
                        <div class="n-meta">
                            <c:if test="${not empty n.poemTitle}">《<c:out value="${n.poemTitle}"/>》 · </c:if>
                            <fmt:formatDate value="${n.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                            · ${n.isPublic == 1 ? '已公开' : '仅自己可见'}
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="mine-panel" id="panel-fav">
        <c:choose>
            <c:when test="${empty favorites}">
                <p class="empty-inline">还没有收藏。在诗文详情页点击「加入收藏」即可。</p>
            </c:when>
            <c:otherwise>
                <div class="poem-rows library">
                    <c:forEach var="f" items="${favorites}">
                        <c:choose>
                            <c:when test="${f.targetType eq 'POEM'}">
                                <a class="poem-row" href="${ctx}/detail?id=${f.targetId}">
                                    <span class="scope-mark" aria-hidden="true">藏</span>
                                    <span class="row-body">
                                        <span class="row-title"><strong><c:out value="${f.title}"/></strong></span>
                                        <span class="row-line"><c:out value="${f.meta}"/></span>
                                    </span>
                                    <span class="row-arrow">精读
                                        <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                    </span>
                                </a>
                            </c:when>
                            <c:otherwise>
                                <a class="poem-row" href="${ctx}/course/detail?id=${f.targetId}">
                                    <span class="scope-mark extend" aria-hidden="true">课</span>
                                    <span class="row-body">
                                        <span class="row-title"><strong><c:out value="${f.title}"/></strong></span>
                                        <span class="row-line"><c:out value="${f.meta}"/></span>
                                    </span>
                                    <span class="row-arrow">查看
                                        <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>
                                    </span>
                                </a>
                            </c:otherwise>
                        </c:choose>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
