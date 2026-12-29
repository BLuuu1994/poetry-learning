package com.gsw.ai;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量联网搜索：优先抓取百度中文搜索结果，失败或为空时降级到 Bing。
 * 仅用于 AI 助教补充站外资料，无第三方依赖。
 */
public final class AiWebSearch {

    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern NUMERIC_ENTITY = Pattern.compile("&#(x?)([0-9a-fA-F]+);");

    // 百度结果解析
    private static final Pattern BAIDU_MU = Pattern.compile("mu=\"([^\"]+)\"");
    private static final Pattern BAIDU_H3 = Pattern.compile("<h3[^>]*>([\\s\\S]*?)</h3>");
    private static final Pattern BAIDU_HREF = Pattern.compile("<h3[^>]*>[\\s\\S]*?<a[^>]*href=\"([^\"]+)\"");
    private static final Pattern BAIDU_SUMMARY_SPAN = Pattern.compile(
            "<span[^>]*class=\"[^\"]*summary-text[^\"]*\"[^>]*>([\\s\\S]*?)</span>");

    // Bing 结果解析（备用）
    private static final Pattern BING_BLOCK = Pattern.compile("<li[^>]*class=\"b_algo\"[^>]*>([\\s\\S]*?)</li>");
    private static final Pattern BING_TITLE = Pattern.compile("<h2[^>]*>\\s*<a[^>]*href=\"([^\"]+)\"[^>]*>([\\s\\S]*?)</a>");
    private static final Pattern BING_SNIPPET = Pattern.compile("<p[^>]*>([\\s\\S]*?)</p>");

    private AiWebSearch() {}

    public static class Result {
        public String title;
        public String url;
        public String snippet;
    }

    public static List<Result> search(String query, int limit) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) return new ArrayList<>();
        if (q.length() > 100) q = q.substring(0, 100);
        int max = Math.max(1, Math.min(limit, 8));

        List<Result> list = searchBaidu(q, max);
        if (list.isEmpty()) list = searchBing(q, max);
        return list;
    }

    private static List<Result> searchBaidu(String q, int max) {
        List<Result> list = new ArrayList<>();
        String html = httpGet("https://www.baidu.com/s?wd=" + urlEncode(q) + "&ie=utf-8&rn=" + max, 900000);
        if (html == null || html.isEmpty()) return list;

        String[] parts = html.split("(?=<div class=\"result c-container)");
        Set<String> seen = new LinkedHashSet<>();
        for (int i = 1; i < parts.length && list.size() < max; i++) {
            String block = parts[i];
            if (block.length() > 14000) block = block.substring(0, 14000);

            Matcher hm = BAIDU_H3.matcher(block);
            if (!hm.find()) continue;
            String title = cleanText(hm.group(1));
            if (title.isEmpty() || title.length() < 2) continue;

            String link = null;
            Matcher mm = BAIDU_MU.matcher(block);
            if (mm.find()) link = normalizeUrl(unescapeHtml(mm.group(1)));
            if (link == null) {
                Matcher am = BAIDU_HREF.matcher(block);
                if (am.find()) link = normalizeUrl(unescapeHtml(am.group(1)));
            }
            if (link == null || !seen.add(link)) continue;

            String snippet = "";
            Matcher sm = BAIDU_SUMMARY_SPAN.matcher(block);
            if (sm.find()) {
                snippet = cleanText(sm.group(1));
            } else {
                int afterH3 = block.indexOf("</h3>");
                if (afterH3 >= 0) {
                    String tail = block.substring(afterH3 + 5, Math.min(block.length(), afterH3 + 1800));
                    int cut = tail.indexOf("\"}],");
                    if (cut > 0) tail = tail.substring(0, cut);
                    snippet = cleanText(tail);
                }
            }
            if (snippet.length() > 260) snippet = snippet.substring(0, 260) + "…";
            if (title.length() > 120) title = title.substring(0, 120) + "…";

            Result r = new Result();
            r.title = title;
            r.url = link;
            r.snippet = snippet;
            list.add(r);
        }
        return list;
    }

    private static List<Result> searchBing(String q, int max) {
        List<Result> list = new ArrayList<>();
        String html = httpGet("https://cn.bing.com/search?q=" + urlEncode(q)
                + "&setlang=zh-Hans&cc=CN&count=" + max, 800000);
        if (html == null || html.isEmpty()) return list;
        Matcher bm = BING_BLOCK.matcher(html);
        Set<String> seen = new LinkedHashSet<>();
        while (bm.find() && list.size() < max) {
            String block = bm.group(1);
            Matcher tm = BING_TITLE.matcher(block);
            if (!tm.find()) continue;
            String link = normalizeUrl(unescapeHtml(tm.group(1)));
            String title = cleanText(tm.group(2));
            if (link == null || title.isEmpty() || !seen.add(link)) continue;
            String snippet = "";
            Matcher sm = BING_SNIPPET.matcher(block);
            if (sm.find()) snippet = cleanText(sm.group(1));
            if (snippet.length() > 260) snippet = snippet.substring(0, 260) + "…";
            Result r = new Result();
            r.title = title.length() > 120 ? title.substring(0, 120) + "…" : title;
            r.url = link;
            r.snippet = snippet;
            list.add(r);
        }
        return list;
    }

    private static String httpGet(String url, int maxChars) {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(15000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            if (conn.getResponseCode() != 200) return null;
            in = conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                char[] buf = new char[4096];
                int n;
                while ((n = reader.read(buf)) != -1) {
                    sb.append(buf, 0, n);
                    if (sb.length() > maxChars) break;
                }
            }
            return sb.toString();
        } catch (Exception ignored) {
            return null;
        } finally {
            if (in != null) { try { in.close(); } catch (IOException ignored) {} }
            if (conn != null) conn.disconnect();
        }
    }

    private static String urlEncode(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    private static String normalizeUrl(String href) {
        if (href == null) return null;
        String u = href.trim();
        if (u.isEmpty()) return null;
        if (u.startsWith("//")) u = "https:" + u;
        if (u.startsWith("/")) u = "https://cn.bing.com" + u;
        if (u.contains("bing.com/ck/a")) {
            // Bing 跳转链接：u=a1<base64url>，尽量还原真实目标地址
            try {
                int idx = u.indexOf("u=a1");
                if (idx >= 0) {
                    String b64 = u.substring(idx + 4);
                    int amp = b64.indexOf('&');
                    if (amp >= 0) b64 = b64.substring(0, amp);
                    byte[] decoded = Base64.getUrlDecoder().decode(b64);
                    String target = new String(decoded, StandardCharsets.UTF_8);
                    if (target.startsWith("http://") || target.startsWith("https://")) return target;
                }
            } catch (Exception ignored) {}
        }
        if (u.startsWith("http://") || u.startsWith("https://")) return u;
        return null;
    }

    private static String cleanText(String html) {
        if (html == null) return "";
        String s = TAG_PATTERN.matcher(html).replaceAll(" ");
        s = unescapeHtml(s);
        return s.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    }

    static String unescapeHtml(String s) {
        if (s == null || s.isEmpty()) return "";
        String r = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'").replace("&nbsp;", " ");
        Matcher m = NUMERIC_ENTITY.matcher(r);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                int cp = m.group(1).isEmpty() ? Integer.parseInt(m.group(2)) : Integer.parseInt(m.group(2), 16);
                String rep = new String(Character.toChars(cp));
                m.appendReplacement(sb, Matcher.quoteReplacement(rep));
            } catch (Exception e) {
                m.appendReplacement(sb, Matcher.quoteReplacement(m.group(0)));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
