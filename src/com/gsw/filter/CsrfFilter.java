package com.gsw.filter;

import com.gsw.common.WebUtil;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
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
 * CSRF 防护：对教师、后台、笔记、评论、进度等写操作 POST 校验会话级 _csrf 令牌。
 * 令牌可通过参数 _csrf、请求头 X-CSRF-Token 或 URL query 中的 _csrf 传递。
 */
public class CsrfFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String method = req.getMethod();
        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;

        // 统一向页面暴露当前会话 CSRF Token（JSP EL ${_csrf}）
        String pathLower = path.toLowerCase();
        if (!pathLower.startsWith("/static/") && !pathLower.startsWith("/prototype/") && !"/favicon.ico".equals(pathLower)) {
            req.setAttribute("_csrf", WebUtil.csrfToken(req));
        }

        if (("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))
                && needCsrf(path)) {
            HttpSession session = req.getSession(false);
            String expected = session == null ? null : (String) session.getAttribute("_csrf");
            String actual = resolveToken(req);
            if (expected == null || actual == null || !expected.equals(actual)) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                String accept = req.getHeader("Accept");
                if ((accept != null && accept.contains("application/json")) || "XMLHttpRequest".equalsIgnoreCase(req.getHeader("X-Requested-With"))) {
                    resp.setContentType("application/json;charset=UTF-8");
                    resp.getWriter().write("{\"ok\":false,\"message\":\"页面安全校验已过期，请刷新页面后重试\"}");
                } else {
                    req.setAttribute("errorMsg", "表单安全校验失败（CSRF Token 缺失或过期），请返回上一页刷新后重试");
                    req.getRequestDispatcher("/WEB-INF/jsp/error.jsp").forward(req, resp);
                }
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean needCsrf(String path) {
        return path.startsWith("/admin") || path.startsWith("/teacher")
                || "/note".equals(path) || path.startsWith("/comment")
                || "/learning".equals(path) || "/favorite".equals(path);
    }

    static String resolveToken(HttpServletRequest req) {
        String header = req.getHeader("X-CSRF-Token");
        if (header != null && !header.trim().isEmpty()) return header.trim();

        // query string 对普通表单与 multipart 表单都可靠，不触发 multipart 解析
        String qs = req.getQueryString();
        String fromQs = findInQuery(qs, "_csrf");
        if (fromQs != null && !fromQs.isEmpty()) return fromQs;

        String ct = req.getContentType();
        if (ct == null || !ct.toLowerCase().startsWith("multipart/")) {
            String p = req.getParameter("_csrf");
            if (p != null && !p.isEmpty()) return p;
        }
        return null;
    }

    private static String findInQuery(String qs, String key) {
        if (qs == null || qs.isEmpty()) return null;
        for (String pair : qs.split("&")) {
            int idx = pair.indexOf('=');
            if (idx <= 0) continue;
            try {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name());
                if (key.equals(k)) {
                    return URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name());
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    @Override
    public void destroy() {}
}
