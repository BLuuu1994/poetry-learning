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
        int n = Math.max(0, counter.decrementAndGet());
        se.getSession().getServletContext().setAttribute("onlineCount", n);
    }
}
