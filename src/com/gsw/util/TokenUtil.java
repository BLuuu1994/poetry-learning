package com.gsw.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.Properties;

/**
 * 登录令牌工具：生成随机令牌、计算 SHA-256 摘要、计算过期时间。
 */
public final class TokenUtil {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;
    private static final int EXPIRE_HOURS;

    static {
        int hours = 168; // 默认 7 天
        try (InputStream in = TokenUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                Properties props = new Properties();
                props.load(in);
                String v = props.getProperty("token.expireHours");
                if (v != null && !v.trim().isEmpty()) {
                    int parsed = Integer.parseInt(v.trim());
                    if (parsed > 0) hours = parsed;
                }
            }
        } catch (IOException | NumberFormatException ignored) {
            // 配置缺失时使用默认有效期
        }
        EXPIRE_HOURS = hours;
    }

    private TokenUtil() {}

    /** 生成 32 字节随机令牌（Base64URL，无填充），便于放入 Cookie 与请求头 */
    public static String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** 数据库只保存令牌摘要，避免明文令牌落库 */
    public static String hash(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >>> 4) & 0x0f, 16));
                sb.append(Character.forDigit(b & 0x0f, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前环境不支持 SHA-256", e);
        }
    }

    public static Date expireAt() {
        return new Date(System.currentTimeMillis() + EXPIRE_HOURS * 3600_000L);
    }

    public static int expireSeconds() {
        long seconds = EXPIRE_HOURS * 3600L;
        return seconds > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) seconds;
    }
}
