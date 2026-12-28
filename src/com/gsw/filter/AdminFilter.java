package com.gsw.filter;

import com.gsw.bean.User;
import java.io.IOException;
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
 * 管理员权限过滤器：仅允许 ADMIN 角色访问 /admin/*；其余已登录用户返回 403。
 */
public class AdminFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");

        if (user == null) {
            String uri = request.getRequestURI();
            String qs = request.getQueryString();
            String target = qs == null ? uri : uri + "?" + qs;
            response.sendRedirect(request.getContextPath() + "/login?redirect=" + java.net.URLEncoder.encode(target, "UTF-8"));
            return;
        }
        if (!"ADMIN".equals(user.getRole())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("forbiddenMsg", "当前账号（角色：" + user.getRole() + "）无权访问管理员后台，请使用管理员账号登录");
            request.getRequestDispatcher("/WEB-INF/jsp/403.jsp").forward(request, response);
            return;
        }
        chain.doFilter(req, resp);
    }

    @Override
    public void destroy() {}
}
