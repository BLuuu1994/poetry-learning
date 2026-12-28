package com.gsw.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 登录失败限流器（内存滑动窗口 + 冷却锁定）：
 * - 单 IP + 单用户名 10 分钟内失败 5 次 → 锁定 10 分钟；
 * - 单 IP 10 分钟内失败 30 次 → 锁定 10 分钟（防同一来源枚举大量不同用户名）；
 * - 登录成功清除该 IP+用户名的失败计数（IP 计数保留自然衰减，防口令 stuffing 借助成功账号重置配额）。
 * 纯内存实现，方法支持传入时间戳便于确定性单元测试。
 */
public final class LoginRateLimiter {

    public static final int MAX_USER_FAILS = 5;
    public static final int MAX_IP_FAILS = 30;
    public static final long WINDOW_MS = 10L * 60L * 1000L;
    public static final long LOCK_MS = 10L * 60L * 1000L;

    private static final LoginRateLimiter INSTANCE = new LoginRateLimiter();

    public static LoginRateLimiter getInstance() {
        return INSTANCE;
    }

    private static final class Bucket {
        long windowStart;
        int fails;
        long lockedUntil;
        long lastSeen;
    }

    private final ConcurrentHashMap<String, Bucket> userBuckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Bucket> ipBuckets = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong();

    public LoginRateLimiter() {}

    private static String userKey(String ip, String username) {
        String u = username == null ? "" : username.trim().toLowerCase(java.util.Locale.ROOT);
        return safeIp(ip) + "|" + u;
    }

    private static String safeIp(String ip) {
        return ip == null || ip.trim().isEmpty() ? "unknown" : ip.trim();
    }

    private long bucketRemaining(Bucket b, long nowMs) {
        if (b == null) return 0L;
        if (b.lockedUntil > nowMs) return (b.lockedUntil - nowMs + 999L) / 1000L;
        return 0L;
    }

    public long lockRemainingSeconds(String ip, String username) {
        return lockRemainingSeconds(ip, username, System.currentTimeMillis());
    }

    public long lockRemainingSeconds(String ip, String username, long nowMs) {
        long r1 = bucketRemaining(userBuckets.get(userKey(ip, username)), nowMs);
        long r2 = bucketRemaining(ipBuckets.get(safeIp(ip)), nowMs);
        return Math.max(r1, r2);
    }

    public void onFailure(String ip, String username) {
        onFailure(ip, username, System.currentTimeMillis());
    }

    public void onFailure(String ip, String username, long nowMs) {
        bump(userBuckets, userKey(ip, username), MAX_USER_FAILS, nowMs);
        bump(ipBuckets, safeIp(ip), MAX_IP_FAILS, nowMs);
        // 防止恶意伪造海量不同用户名/IP 导致内存无界增长：定期清理过期桶
        if (counter.incrementAndGet() % 512 == 0) {
            userBuckets.entrySet().removeIf(e -> expired(e.getValue(), nowMs));
            ipBuckets.entrySet().removeIf(e -> expired(e.getValue(), nowMs));
        }
    }

    private boolean expired(Bucket b, long nowMs) {
        if (b == null) return true;
        return b.lockedUntil <= nowMs && (nowMs - b.lastSeen) > WINDOW_MS;
    }

    private void bump(Map<String, Bucket> map, String key, int maxFails, long nowMs) {
        map.compute(key, (k, old) -> {
            Bucket b = old;
            if (b == null || (nowMs - b.windowStart) > WINDOW_MS) {
                b = new Bucket();
                b.windowStart = nowMs;
                b.fails = 0;
            }
            b.lastSeen = nowMs;
            b.fails++;
            if (b.fails >= maxFails) {
                b.lockedUntil = nowMs + LOCK_MS;
                b.fails = 0;
                b.windowStart = nowMs;
            }
            return b;
        });
    }

    public void onSuccess(String ip, String username) {
        userBuckets.remove(userKey(ip, username));
    }
}
