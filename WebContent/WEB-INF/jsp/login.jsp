<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value=""/>
<%@ include file="/WEB-INF/jsp/common/header.jspf" %>

<div class="container">
    <div class="auth-layout">
        <div class="auth-quote">
            <div class="quote-wrap">
                <div class="vquote">书读百遍，<br>其义自见。</div>
                <div class="vsource">《三国志 · 魏志 · 王肃传》注引</div>
            </div>
            <span class="seal" aria-hidden="true">詩</span>
        </div>

        <div class="auth-form-wrap">
            <div class="auth-switch" role="tablist" aria-label="登录或注册">
                <button type="button" class="is-active" role="tab" aria-selected="true">登录</button>
                <button type="button" role="tab" aria-selected="false" onclick="location.href='${ctx}/register'">注册</button>
            </div>

            <form class="auth-panel is-active" action="${ctx}/login" method="post" novalidate>
                            <input type="hidden" name="_csrf" value="${_csrf}"/>
                <c:if test="${not empty error}">
                    <div class="form-error"><c:out value="${error}"/></div>
                </c:if>
                <input type="hidden" name="redirect" value="${empty redirect ? param.redirect : redirect}">

                <div class="field">
                    <label for="loginUser">用户名</label>
                    <input type="text" id="loginUser" name="username" value="<c:out value='${empty username ? param.username : username}'/>" placeholder="请输入用户名" autocomplete="username" required>
                </div>
                <div class="field">
                    <label for="loginPass">密码</label>
                    <input type="password" id="loginPass" name="password" placeholder="请输入密码" autocomplete="current-password" required>
                </div>
                <button class="btn btn-primary auth-submit" type="submit">登 录</button>
                <p class="auth-alt">还没有账号？<a href="${ctx}/register" style="color:var(--accent);border-bottom:1px dashed rgba(168,50,45,.4)">现在注册</a></p>

                <div class="auth-demo-note">
                    演示账号（密码均为 <strong>12345678</strong>）：<br>
                    学生 <strong>student</strong> · 教师 <strong>teacher</strong> · 管理员 <strong>admin</strong>
                </div>
            </form>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
