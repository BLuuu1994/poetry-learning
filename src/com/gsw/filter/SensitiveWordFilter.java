package com.gsw.filter;

import com.gsw.service.SensitiveWordService;
import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;

/**
 * 敏感词过滤链：包装普通表单请求参数（multipart 请求由 Service 层显式校验，避免提前触发解析）。
 */
public class SensitiveWordFilter implements Filter {

    private final SensitiveWordService wordService = new SensitiveWordService();

    @Override
    public void init(FilterConfig filterConfig) {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        String contentType = http.getContentType();
        if (contentType != null && contentType.toLowerCase().startsWith("multipart/")) {
            chain.doFilter(request, response);
        } else {
            chain.doFilter(new SensitiveRequestWrapper(http, wordService), response);
        }
    }

    @Override
    public void destroy() {}
}
