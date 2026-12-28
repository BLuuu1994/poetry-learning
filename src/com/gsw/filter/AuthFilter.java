package com.gsw.filter;

import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.UserService;
import com.gsw.service.impl.UserServiceImpl;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 令牌鉴权过滤器：
 * 1. 每个动态请求从 Cookie 或 Authorization: Bearer 读取令牌并校验；
 * 2. 校验通过后把用户放入 request / session，供 JSP 与各 Servlet 使用；
 * 3. 受保护路径未携带有效令牌时跳转登录页。
 */
public class AuthFilter implements Filter {

    private static final Set<String> PROTECTED = new HashSet<>(
            Arrays.asList("/mine", "/teacher", "/favorite", "/note", "/admin", "/comment", "/plan"));

    private boolean isProtected(String path) {
        for (String p : PROTECTED) {
            if (path.equals(p) || path.startsWith(p + "/")) return true;
        }
        return false;
    }

    private final UserService userService = new UserServiceImpl();

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需初始化参数
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;

        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;

        // 静态资源不参与令牌解析
        if (path.startsWith("/static/") || path.startsWith("/prototype/") || "/favicon.ico".equals(path)) {
            chain.doFilter(req, resp);
            return;
        }

        String token = WebUtil.readToken(request);
        User user = token == null ? null : userService.findByToken(token);

        HttpSession session = request.getSession(false);
        if (user != null) {
            request.setAttribute("loginUser", user);
            if (session == null) session = request.getSession(true);
            session.setAttribute("loginUser", user);
        } else {
            if (session != null) session.removeAttribute("loginUser");
            if (token != null) WebUtil.clearTokenCookie(request, response);
        }

        if (isProtected(path) && user == null) {
            String query = request.getQueryString();
            String target = query == null ? uri : uri + "?" + query;
            String redirect = URLEncoder.encode(target, "UTF-8");
            response.sendRedirect(ctx + "/login?redirect=" + redirect);
            return;
        }

        chain.doFilter(req, resp);
    }

    @Override
    public void destroy() {
        // 无需清理
    }
}
