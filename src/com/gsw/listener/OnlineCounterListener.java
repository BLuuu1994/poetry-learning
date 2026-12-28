package com.gsw.listener;

import java.util.concurrent.atomic.AtomicInteger;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.http.HttpSessionEvent;
import javax.servlet.http.HttpSessionListener;

/**
 * 在线人数监听：使用 AtomicInteger 写入 ServletContext。
 */
public class OnlineCounterListener implements ServletContextListener, HttpSessionListener {
    private AtomicInteger counter;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        counter = new AtomicInteger(0);
        sce.getServletContext().setAttribute("onlineCount", 0);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // 容器关闭，无需额外清理
    }

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        int n = counter.incrementAndGet();
        se.getSession().getServletContext().setAttribute("onlineCount", n);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        // 底层计数器同样保持 >=0，避免多减后新会话 +1 把负数写回页面
        int n = counter.updateAndGet(v -> v > 0 ? v - 1 : 0);
        se.getSession().getServletContext().setAttribute("onlineCount", n);
    }
}
