package com.gsw.common;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public final class WebUtil {

    public static final String TOKEN_COOKIE = "GSW_TOKEN";

    private WebUtil() {}

    public static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    public static int intParam(HttpServletRequest req, String name, int defaultVal) {
        try {
            return Integer.parseInt(param(req, name));
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    public static void flash(HttpServletRequest req, String message, String type) {
        HttpSession session = req.getSession();
        session.setAttribute("flash", message);
        session.setAttribute("flashType", type == null ? "success" : type);
    }

    /** 读取登录令牌：优先 Authorization: Bearer，其次 Cookie */
    public static String readToken(HttpServletRequest req) {
        String auth = req.getHeader("Authorization");
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = auth.substring(7).trim();
            if (!token.isEmpty()) return token;
        }
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (TOKEN_COOKIE.equals(c.getName()) && c.getValue() != null) {
                    String token = c.getValue().trim();
                    if (!token.isEmpty()) return token;
                }
            }
        }
        return null;
    }

    public static void writeTokenCookie(HttpServletRequest req, HttpServletResponse resp, String token, int maxAge) {
        Cookie c = new Cookie(TOKEN_COOKIE, token);
        c.setHttpOnly(true);
        c.setPath(cookiePath(req));
        c.setMaxAge(maxAge);
        resp.addCookie(c);
    }

    public static void clearTokenCookie(HttpServletRequest req, HttpServletResponse resp) {
        Cookie c = new Cookie(TOKEN_COOKIE, "");
        c.setHttpOnly(true);
        c.setPath(cookiePath(req));
        c.setMaxAge(0);
        resp.addCookie(c);
    }

    /** 获取或生成会话级 CSRF Token，供页面表单与 AJAX 使用 */
    public static String csrfToken(HttpServletRequest req) {
        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute("_csrf");
        if (token == null || token.isEmpty()) {
            token = java.util.UUID.randomUUID().toString().replace("-", "");
            session.setAttribute("_csrf", token);
        }
        return token;
    }

    /** 客户端 IP（兼容反向代理首跳 X-Forwarded-For） */
    public static String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.trim().isEmpty()) {
            return xff.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    private static String cookiePath(HttpServletRequest req) {
        String ctx = req.getContextPath();
        return (ctx == null || ctx.isEmpty()) ? "/" : ctx;
    }

    /** 仅允许站内路径，防止开放重定向 */
    public static String safeRedirect(HttpServletRequest req, String redirect, String fallback) {
        String ctx = req.getContextPath();
        if (redirect != null && !redirect.trim().isEmpty()) {
            String r = redirect.trim();
            if (r.startsWith(ctx + "/") || r.equals(ctx)) return r;
            if (r.startsWith("/") && !r.startsWith("//")) {
                if (r.startsWith(ctx + "/")) return r;
                return ctx + r;
            }
        }
        return ctx + fallback;
    }
}
