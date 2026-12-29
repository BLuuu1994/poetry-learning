package com.gsw.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * AI 智能助教配置读取：classpath 下的 ai.properties，支持环境变量 / 系统属性覆盖。
 * 优先级：环境变量 > -Dgsw.xxx 系统属性 > ai.properties。
 */
public final class AiConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = AiConfig.class.getClassLoader().getResourceAsStream("ai.properties")) {
            if (in != null) PROPS.load(in);
        } catch (IOException ignored) {
            // 配置缺失时使用默认值，isConfigured() 会返回 false 并在页面给出友好提示
        }
    }

    private AiConfig() {}

    private static String get(String key, String envName, String defaultVal) {
        String v = System.getenv(envName);
        if (v != null && !v.trim().isEmpty()) return v.trim();
        v = System.getProperty("gsw." + key);
        if (v != null && !v.trim().isEmpty()) return v.trim();
        v = PROPS.getProperty(key);
        if (v != null && !v.trim().isEmpty()) return v.trim();
        return defaultVal;
    }

    private static int getInt(String key, String envName, int defaultVal, int min, int max) {
        try {
            int v = Integer.parseInt(get(key, envName, String.valueOf(defaultVal)));
            return Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    public static String getBaseUrl() {
        String url = get("ai.baseUrl", "GSW_AI_BASE_URL", "https://api.deepseek.com");
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        return url;
    }

    public static String getApiKey() {
        return get("ai.apiKey", "GSW_AI_API_KEY", "");
    }

    public static String getModel() {
        return get("ai.model", "GSW_AI_MODEL", "deepseek-flash");
    }

    public static int getMaxTokens() {
        return getInt("ai.maxTokens", "GSW_AI_MAX_TOKENS", 2048, 256, 8192);
    }

    public static double getTemperature() {
        try {
            double v = Double.parseDouble(get("ai.temperature", "GSW_AI_TEMPERATURE", "0.7"));
            return Math.max(0.0, Math.min(1.5, v));
        } catch (NumberFormatException e) {
            return 0.7;
        }
    }

    public static int getTimeoutSeconds() {
        return getInt("ai.timeoutSeconds", "GSW_AI_TIMEOUT_SECONDS", 90, 10, 300);
    }

    public static boolean isThinkingEnabled() {
        return "enabled".equalsIgnoreCase(get("ai.thinking", "GSW_AI_THINKING", "disabled"));
    }

    public static int getMaxToolRounds() {
        return getInt("ai.maxToolRounds", "GSW_AI_MAX_TOOL_ROUNDS", 4, 1, 8);
    }

    /** 是否已配置可用的 API Key（占位符视为未配置） */
    public static boolean isConfigured() {
        String key = getApiKey();
        return key != null && !key.isEmpty() && !key.startsWith("your_") && key.length() >= 8;
    }
}
