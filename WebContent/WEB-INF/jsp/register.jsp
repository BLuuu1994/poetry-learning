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
                <button type="button" role="tab" aria-selected="false" onclick="location.href='${ctx}/login'">登录</button>
                <button type="button" class="is-active" role="tab" aria-selected="true">注册</button>
            </div>

            <form id="registerForm" class="auth-panel is-active" action="${ctx}/register?_csrf=${_csrf}" method="post" enctype="multipart/form-data" novalidate>
                <input type="hidden" name="_csrf" value="${_csrf}"/>
                <c:if test="${not empty error}">
                    <div class="form-error"><c:out value="${error}"/></div>
                </c:if>

                <div class="field">
                    <label for="regUser">用户名</label>
                    <input type="text" id="regUser" name="username" value="<c:out value='${username}'/>" placeholder="4–20 位字母、数字或下划线" autocomplete="username" maxlength="20" required>
                    <div class="hint">注册一律为学生身份，教师账号由管理员在后台授予。</div>
                </div>
                <div class="field-row">
                    <div class="field">
                        <label for="regPass">密码</label>
                        <input type="password" id="regPass" name="password" placeholder="8–64 位，含字母与数字" autocomplete="new-password" maxlength="64" required>
                    </div>
                    <div class="field">
                        <label for="regPass2">确认密码</label>
                        <input type="password" id="regPass2" name="confirmPassword" placeholder="再次输入密码" autocomplete="new-password" maxlength="64" required>
                    </div>
                </div>
                <div class="field">
                    <label for="regNick">昵称（选填）</label>
                    <input type="text" id="regNick" name="nickname" value="<c:out value='${nickname}'/>" placeholder="展示在页头的称呼，不超过 20 字" maxlength="20">
                </div>
                <div class="field">
                    <label>学段</label>
                    <div class="radio-row">
                        <label><input type="radio" name="stage" value="小学" ${stage eq '小学' ? 'checked' : ''}>小学</label>
                        <label><input type="radio" name="stage" value="初中" ${empty stage || stage eq '初中' ? 'checked' : ''}>初中</label>
                        <label><input type="radio" name="stage" value="高中" ${stage eq '高中' ? 'checked' : ''}>高中</label>
                        <label><input type="radio" name="stage" value="成人" ${stage eq '成人' ? 'checked' : ''}>成人</label>
                    </div>
                </div>
                <div class="field">
                    <label for="regEdition">教材版本</label>
                    <select id="regEdition" name="textbookEdition">
                        <option value="部编版" ${empty textbookEdition || textbookEdition eq '部编版' ? 'selected' : ''}>部编版（统编版）</option>
                        <option value="人教版" ${textbookEdition eq '人教版' ? 'selected' : ''}>人教版</option>
                        <option value="苏教版" ${textbookEdition eq '苏教版' ? 'selected' : ''}>苏教版</option>
                        <option value="北师大版" ${textbookEdition eq '北师大版' ? 'selected' : ''}>北师大版</option>
                        <option value="其他" ${textbookEdition eq '其他' ? 'selected' : ''}>其他 / 暂未确定</option>
                    </select>
                </div>
                <div class="field">
                    <label for="regEmail">邮箱（选填）</label>
                    <input type="email" id="regEmail" name="email" value="<c:out value='${email}'/>" placeholder="例如 student@example.com" maxlength="100">
                </div>
                <div class="field">
                    <label for="regGoal">学习目标（选填）</label>
                    <textarea id="regGoal" name="studyGoal" rows="3" maxlength="300" placeholder="例如：本学期背熟初中必背篇目，重点掌握《木兰诗》《诗经》赏析"><c:out value="${studyGoal}"/></textarea>
                    <div class="hint">请文明表达，不当用语将被替换或拒绝提交。</div>
                </div>
                <div class="field">
                    <label for="regAvatar">头像（选填，JPG/PNG/WEBP/GIF，最大 5MB）</label>
                    <input type="file" id="regAvatar" name="avatarFile" accept=".jpg,.jpeg,.png,.webp,.gif,image/jpeg,image/png,image/webp,image/gif">
                </div>
                <div class="field">
                    <div class="check-row">
                        <label><input type="checkbox" id="agree" name="agree" value="1" ${agree eq '1' || agree eq 'on' ? 'checked' : ''}>我已阅读并同意《用户协议》与<a href="${ctx}/rules" target="_blank" style="color:var(--accent)">《用户使用红线》</a></label>
                    </div>
                </div>
                <button class="btn btn-primary auth-submit" type="submit">注 册</button>
                <p class="auth-alt">已有账号？<a href="${ctx}/login" style="color:var(--accent);border-bottom:1px dashed rgba(168,50,45,.4)">直接登录</a></p>
            </form>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/common/footer.jspf" %>
