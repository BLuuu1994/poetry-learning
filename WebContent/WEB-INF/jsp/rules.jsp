<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value=""/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="page-head">
    <div class="container">
        <h1>用户使用红线公约</h1>
        <p class="sub">以下规则由服务端程序强制校验执行，不依赖前端页面限制；违反红线将导致内容屏蔽、驳回、下架、清理或账号封禁。</p>
    </div>
</div>

<div class="container" style="max-width:920px">
    <div class="form-card">
        <h3>一、账号与身份红线</h3>
        <ul style="line-height:2;padding-left:20px">
            <li>用户名仅限 <b>4–20 位字母、数字或下划线</b>；密码 <b>8–64 位且必须同时含字母和数字</b>，禁止纯数字弱口令与前后空格。</li>
            <li>公开注册身份<b>一律为学生</b>，篡改请求伪造教师/管理员角色无效；教师权限仅由管理员授予。</li>
            <li>注册必须勾选同意《用户使用红线公约》；邮箱格式、学段与教材版本须符合白名单。</li>
            <li>登录连续失败 <b>5 次锁定 10 分钟</b>（同一 IP 10 分钟内累计失败 30 次亦锁定 10 分钟，防暴力破解与账号枚举）。</li>
            <li>被管理员禁用的账号，所有已登录令牌<b>立即失效</b>并跳回登录页；主管理员账号受保护不可被禁用。</li>
        </ul>
    </div>

    <div class="form-card">
        <h3>二、内容发布与评论笔记红线</h3>
        <ul style="line-height:2;padding-left:20px">
            <li>所有用户提交的昵称、学习目标、笔记、课程简介/讲义、课程评论均经过<b>敏感词过滤</b>：一级词替换为「＊」后再入库，二级高危词直接拦截并提示修改。</li>
            <li>课程评论与公开笔记默认进入<b>待审核状态（PENDING）</b>，管理员审核通过前不公开展示；未公开或被驳回内容不对外传播。</li>
            <li>他人私有笔记、草稿课程、待审核课程仅本人或管理员可预览，越权访问返回 404 或 403。</li>
        </ul>
    </div>

    <div class="form-card">
        <h3>三、练习与考试纪律红线</h3>
        <ul style="line-height:2;padding-left:20px">
            <li>交卷、评论、笔记、收藏、进度上报、教师与后台写操作均必须携带有效 <b>CSRF Token</b>，缺失或过期返回 403 拒绝执行。</li>
            <li>每次交卷绑定<b>一次性 formToken</b> 与数据库唯一约束：双击、刷新、后退重放或脚本重复 POST 同一表单，<b>只入库一次</b>。</li>
            <li>简答题（ESSAY）标记为<b>待批阅（-1）</b>，不计入客观题得分（满分 80 分），也<b>不进入错题本</b>；错题仅统计客观题答错项。</li>
            <li>整卷答题用时服务端记录（0–86400 秒），整卷作答记录在同一数据库事务中写入，失败整体回滚不留半截答卷。</li>
        </ul>
    </div>

    <div class="form-card">
        <h3>四、文件上传与媒体访问红线</h3>
        <ul style="line-height:2;padding-left:20px">
            <li>上传执行<b>扩展名 + MIME + 文件头魔数</b>三重白名单与大小限制：视频（MP4/WEBM，≤80MB）、音频（MP3/WAV/M4A，≤30MB）、图片/头像（JPG/PNG/WEBP/GIF，≤5MB）。</li>
            <li>可执行脚本（如改后缀的 .jsp）、伪造图片/视频、超限文件（如 81MB 视频）一律拒绝，超限请求磁盘零写入。</li>
            <li>文件统一 UUID 重命名、临时文件原子改名并存放于外部目录，路径参数严格防目录遍历；严禁盗用他人附件或越权播放未公开课程视频。</li>
            <li>教师课程需提交审核并通过后前台公开可见；删除课程需弹窗输入完整标题确认，删除后同步清理附件记录与物理文件。</li>
        </ul>
    </div>
</div>
<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
