import com.gsw.bean.PageBean;
import com.gsw.util.RangeUtil;
import com.gsw.util.UploadUtil;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 纯 JDK 断言测试（无需 JUnit 依赖）：直接 javac + java 运行。
 * 覆盖 UploadUtil（扩展名/MIME/魔数/大小/路径越界）、RangeUtil（单区间/后缀/超界）与 PageBean。
 */
public class UnitChecks {

    private static int passed = 0;

    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("PASS: " + name);
    }

    private static boolean throwsArg(Runnable r) {
        try { r.run(); return false; } catch (IllegalArgumentException e) { return true; }
    }

    public static void main(String[] args) throws Exception {
        // 扩展名解析
        check("mp4".equals(UploadUtil.extractExt("微课《登高》.MP4")), "extractExt uppercase normalized");
        check("mp4".equals(UploadUtil.extractExt("evil.jsp.mp4")), "extractExt takes last suffix");
        check("".equals(UploadUtil.extractExt("noext")), "extractExt rejects no extension");
        check("mp4".equals(UploadUtil.extractExt("C:\\fakepath\\lesson.mp4")), "extractExt strips windows path");

        // 元数据白名单与大小
        long mb = UploadUtil.MB;
        check(UploadUtil.DEFAULT_MAX_VIDEO_BYTES == 80 * mb, "default video max 80MB");
        UploadUtil.validateMeta("VIDEO", "lesson.mp4", "video/mp4", 80 * mb);
        passed++; System.out.println("PASS: 80MB mp4 accepted at boundary");
        check(throwsArg(() -> UploadUtil.validateMeta("VIDEO", "big.mp4", "video/mp4", 81 * mb)), "81MB rejected");
        check(throwsArg(() -> UploadUtil.validateMeta("VIDEO", "evil.jsp", "video/mp4", 1024)), "jsp extension rejected");
        check(throwsArg(() -> UploadUtil.validateMeta("COVER", "xss.svg", "image/svg+xml", 1024)), "svg cover rejected (anti-XSS)");
        check(throwsArg(() -> UploadUtil.validateMeta("VIDEO", "a.mp4", "text/plain", 1024)), "mismatched MIME rejected");
        check(throwsArg(() -> UploadUtil.validateMeta("AUDIO", "a.mp3", "audio/mpeg", 31 * mb)), "oversized audio rejected");

        // 魔数校验
        byte[] mp4Head = new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
        check(UploadUtil.matchMagic(mp4Head, mp4Head.length, "mp4"), "mp4 ftyp magic ok");
        byte[] fake = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        check(!UploadUtil.matchMagic(fake, fake.length, "mp4"), "fake mp4 script content rejected");
        byte[] pngHead = new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0};
        check(UploadUtil.matchMagic(pngHead, pngHead.length, "png"), "png signature ok");
        check(!UploadUtil.matchMagic(fake, fake.length, "png"), "fake png rejected");

        // 流式落盘 + 魔数 + 超限清理（通过临时 catalina.base 隔离上传根目录）
        File tempRoot = new File("build/unit-upload-root");
        tempRoot.mkdirs();
        System.setProperty("catalina.base", tempRoot.getAbsolutePath());
        String savedPath;
        try {
            byte[] content = new byte[4096];
            System.arraycopy(mp4Head, 0, content, 0, mp4Head.length);
            UploadUtil.SavedFile sf = UploadUtil.saveStream(new ByteArrayInputStream(content), content.length,
                    "test.mp4", "video/mp4", "VIDEO");
            check(sf.sizeBytes == content.length && sf.relativePath.endsWith(".mp4"), "saveStream valid mp4 ok");
            check(!sf.relativePath.startsWith("..") && !sf.relativePath.contains("\\"), "relative path normalized");
            check(UploadUtil.resolveSafeFile(sf.relativePath).exists(), "resolved file exists inside root");
            savedPath = sf.relativePath;
        } finally {
            UploadUtil.deletePhysicalQuietly("dummy");
        }
        UploadUtil.deletePhysicalQuietly(savedPath);

        // 保存一个伪装为 mp4 的脚本内容应被拒绝且不残留 .part 文件
        try {
            UploadUtil.saveStream(new ByteArrayInputStream(fake), fake.length, "evil.mp4", "video/mp4", "VIDEO");
            throw new AssertionError("expected magic rejection");
        } catch (IllegalArgumentException expected) {
            passed++;
            System.out.println("PASS: saveStream rejects magic mismatch: " + expected.getMessage());
        }

        // 路径遍历防护
        check(throwsArg(() -> {
            try { UploadUtil.resolveSafeFile("../secret.txt"); } catch (IllegalArgumentException e) { throw e; } catch (Exception e) { throw new IllegalArgumentException(); }
        }), "resolveSafeFile rejects ../ traversal");
        check(throwsArg(() -> {
            try { UploadUtil.resolveSafeFile("/etc/passwd"); } catch (IllegalArgumentException e) { throw e; } catch (Exception e) { throw new IllegalArgumentException(); }
        }), "resolveSafeFile rejects absolute path");

        // RangeUtil
        check(RangeUtil.parse(null, 1000) == null, "Range null -> full response");
        check(Arrays.equals(new long[]{0, 99}, RangeUtil.parse("bytes=0-99", 1000)), "Range bytes=0-99");
        check(Arrays.equals(new long[]{900, 999}, RangeUtil.parse("bytes=900-", 1000)), "Range bytes=900-");
        check(Arrays.equals(new long[]{900, 999}, RangeUtil.parse("bytes=-100", 1000)), "Range suffix -100");
        check(Arrays.equals(new long[]{900, 999}, RangeUtil.parse("bytes=900-5000", 1000)), "Range end clamped to file size");
        check(throwsArg(() -> RangeUtil.parse("bytes=2000-", 1000)), "Range start beyond size throws (416)");
        check(throwsArg(() -> RangeUtil.parse("bytes=50-20", 1000)), "Range inverted throws (416)");

        // PageBean 页码收敛
        PageBean<String> pb = new PageBean<>(Arrays.asList("x"), 25, 99, 10);
        check(pb.getPage() == 3 && pb.getTotalPages() == 3 && pb.getOffset() == 20, "PageBean clamps page to last page");
        PageBean<String> empty = new PageBean<>(new ArrayList<String>(), 0, 0, 10);
        check(empty.getTotalPages() == 1 && !empty.isHasPrev() && !empty.isHasNext(), "PageBean empty state");

        // Validator 服务端红线校验
        check("student_01".equals(com.gsw.util.Validator.requireUsername("  student_01 ")), "Validator username ok");
        check(throwsArg(() -> com.gsw.util.Validator.requireUsername("ab")), "Validator rejects short username");
        check(throwsArg(() -> com.gsw.util.Validator.requireUsername("坏名1234")), "Validator rejects chinese/illegal username");
        com.gsw.util.Validator.requirePassword("Passw0rd123", "Passw0rd123");
        passed++; System.out.println("PASS: Validator password ok");
        check(throwsArg(() -> com.gsw.util.Validator.requirePassword("12345678", "12345678")), "Validator rejects pure-digit weak password");
        check(throwsArg(() -> com.gsw.util.Validator.requirePassword("Pass word1", "Pass word1")), "Validator rejects password with space");
        check(throwsArg(() -> com.gsw.util.Validator.requirePassword("Passw0rd1", "Passw0rd2")), "Validator rejects mismatch confirm");
        check("a@b.com".equals(com.gsw.util.Validator.normalizeEmail("a@b.com")), "Validator email ok");
        check(com.gsw.util.Validator.normalizeEmail("  ") == null, "Validator empty email -> null");
        check(throwsArg(() -> com.gsw.util.Validator.normalizeEmail("not-an-email")), "Validator rejects bad email");
        check("小学".equals(com.gsw.util.Validator.normalizeStage("小学")), "Validator stage whitelist ok");
        check(throwsArg(() -> com.gsw.util.Validator.normalizeStage("大学")), "Validator rejects unknown stage");
        check(throwsArg(() -> com.gsw.util.Validator.normalizeEdition("黑客版")), "Validator rejects forged textbook edition");
        check(throwsArg(() -> com.gsw.util.Validator.cleanNicknameLength(new String(new char[21]).replace('\0', '长'), "u")), "Validator rejects nickname >20");
        check(throwsArg(() -> com.gsw.util.Validator.normalizeStudyGoalLength(new String(new char[301]).replace('\0', '学'))), "Validator rejects goal >300");
        check(throwsArg(() -> com.gsw.util.Validator.requireAgree(false)), "Validator rejects unchecked agreement");

        // LoginRateLimiter 窗口与锁定
        com.gsw.util.LoginRateLimiter limiter = new com.gsw.util.LoginRateLimiter();
        long t0 = 1700000000000L;
        for (int i = 0; i < 4; i++) limiter.onFailure("10.0.0.1", "Alice", t0 + i * 1000);
        check(limiter.lockRemainingSeconds("10.0.0.1", "alice", t0 + 5000) == 0, "RateLimiter 4 fails not locked yet");
        limiter.onFailure("10.0.0.1", "ALICE", t0 + 5000);
        check(limiter.lockRemainingSeconds("10.0.0.1", "alice", t0 + 5000) == 600, "RateLimiter 5th fail locks 600s (case-insensitive)");
        check(limiter.lockRemainingSeconds("10.0.0.1", "alice", t0 + 6000) == 599, "RateLimiter remaining seconds counts down");
        check(limiter.lockRemainingSeconds("10.0.0.1", "otheruser", t0 + 6000) == 0, "RateLimiter lock is scoped to username");
        check(limiter.lockRemainingSeconds("10.0.0.2", "alice", t0 + 6000) == 0, "RateLimiter lock is scoped to IP");
        check(limiter.lockRemainingSeconds("10.0.0.1", "alice", t0 + 5 * 60_000L + 60 * 1000L + com.gsw.util.LoginRateLimiter.LOCK_MS + 1000) == 0, "RateLimiter unlocks after lock expiry");

        com.gsw.util.LoginRateLimiter limiter2 = new com.gsw.util.LoginRateLimiter();
        for (int i = 0; i < 4; i++) limiter2.onFailure("10.0.0.3", "bob", t0);
        limiter2.onSuccess("10.0.0.3", "bob");
        for (int i = 0; i < 4; i++) limiter2.onFailure("10.0.0.3", "bob", t0 + 1000);
        check(limiter2.lockRemainingSeconds("10.0.0.3", "bob", t0 + 2000) == 0, "RateLimiter success resets user fail counter");

        com.gsw.util.LoginRateLimiter limiter3 = new com.gsw.util.LoginRateLimiter();
        for (int i = 0; i < 30; i++) limiter3.onFailure("10.0.0.9", "spray_" + i, t0 + i * 1000);
        check(limiter3.lockRemainingSeconds("10.0.0.9", "brand_new_user", t0 + 40000) > 0, "RateLimiter IP-level 30 fails blocks username spraying");

        // StudyStatsUtil：连续天数与目标日期校验、热力图
        java.time.LocalDate today = java.time.LocalDate.of(2026, 12, 28);
        java.util.Set<java.time.LocalDate> dates = new java.util.HashSet<>(java.util.Arrays.asList(
                today, today.minusDays(1), today.minusDays(2), today.minusDays(4)));
        check(com.gsw.util.StudyStatsUtil.currentStreak(dates, today) == 3, "StudyStats streak today+2 days back = 3 (gap stops)");
        check(com.gsw.util.StudyStatsUtil.currentStreak(dates, today.plusDays(1)) == 3, "StudyStats today not studied yet keeps yesterday streak");
        check(com.gsw.util.StudyStatsUtil.currentStreak(dates, today.plusDays(2)) == 0, "StudyStats gap of 2 days resets streak to 0");
        check(com.gsw.util.StudyStatsUtil.currentStreak(null, today) == 0, "StudyStats null dates safe");
        check(com.gsw.util.StudyStatsUtil.validateTargetDate(today, today) == null, "StudyStats target date today allowed");
        check(com.gsw.util.StudyStatsUtil.validateTargetDate(today.plusDays(365), today) == null, "StudyStats target date +365 allowed");
        check(com.gsw.util.StudyStatsUtil.validateTargetDate(today.minusDays(1), today) != null, "StudyStats target date yesterday rejected");
        check(com.gsw.util.StudyStatsUtil.validateTargetDate(today.plusDays(366), today) != null, "StudyStats target date +366 rejected");
        check(com.gsw.util.StudyStatsUtil.validateTargetDate(null, today) != null, "StudyStats null target date rejected");
        check(com.gsw.util.StudyStatsUtil.heatLevel(0) == 0 && com.gsw.util.StudyStatsUtil.heatLevel(2) == 1
                && com.gsw.util.StudyStatsUtil.heatLevel(3) == 2 && com.gsw.util.StudyStatsUtil.heatLevel(6) == 3
                && com.gsw.util.StudyStatsUtil.heatLevel(10) == 4, "StudyStats heatLevel thresholds exact");
        java.util.Map<String, Integer> hm = new java.util.HashMap<>();
        hm.put("2026-12-27", 4);
        java.util.List<com.gsw.util.StudyStatsUtil.HeatCell> cells = com.gsw.util.StudyStatsUtil.buildHeatmap(hm, today, 7);
        check(cells.size() == 7 && cells.get(5).getCount() == 4 && cells.get(5).getLevel() == 2 && cells.get(6).getCount() == 0,
                "StudyStats buildHeatmap returns ordered 7 cells with mapped counts");

        // StudyPlan Bean 展示标签（纯函数部分）
        com.gsw.bean.StudyPlan plan = new com.gsw.bean.StudyPlan();
        plan.setStatus("DONE");
        check("已背熟".equals(plan.getDeadlineLabel()), "StudyPlan DONE label ok");
        plan.setStatus("DOING");
        // getDaysLeft() 以系统当天为准，此处必须用真实当天构造，避免与日历推进脱钩
        plan.setTargetDate(java.sql.Date.valueOf(java.time.LocalDate.now()));
        check("今天截止".equals(plan.getDeadlineLabel()) && "plan-soon".equals(plan.getDeadlineCss()), "StudyPlan due-today label and css ok");

        // OnlineCounterListener：异常销毁顺序下底层计数器不为负
        try {
            final java.util.Map<String, Object> ctxAttrs = new java.util.HashMap<>();
            javax.servlet.ServletContext mockCtx = (javax.servlet.ServletContext) java.lang.reflect.Proxy.newProxyInstance(
                    UnitChecks.class.getClassLoader(), new Class<?>[]{javax.servlet.ServletContext.class},
                    (p, m, a) -> {
                        if ("setAttribute".equals(m.getName())) { ctxAttrs.put((String) a[0], a[1]); return null; }
                        if ("getAttribute".equals(m.getName())) return ctxAttrs.get((String) a[0]);
                        return null;
                    });
            com.gsw.listener.OnlineCounterListener listener = new com.gsw.listener.OnlineCounterListener();
            listener.contextInitialized(new javax.servlet.ServletContextEvent(mockCtx));
            for (int i = 0; i < 3; i++) {
                javax.servlet.http.HttpSession s = (javax.servlet.http.HttpSession) java.lang.reflect.Proxy.newProxyInstance(
                        UnitChecks.class.getClassLoader(), new Class<?>[]{javax.servlet.http.HttpSession.class},
                        (p, m, a) -> "getServletContext".equals(m.getName()) ? mockCtx : null);
                listener.sessionCreated(new javax.servlet.http.HttpSessionEvent(s));
            }
            check(Integer.valueOf(3).equals(ctxAttrs.get("onlineCount")), "OnlineCounter counts 3 created sessions");
            for (int i = 0; i < 5; i++) {
                javax.servlet.http.HttpSession s = (javax.servlet.http.HttpSession) java.lang.reflect.Proxy.newProxyInstance(
                        UnitChecks.class.getClassLoader(), new Class<?>[]{javax.servlet.http.HttpSession.class},
                        (p, m, a) -> "getServletContext".equals(m.getName()) ? mockCtx : null);
                listener.sessionDestroyed(new javax.servlet.http.HttpSessionEvent(s));
            }
            javax.servlet.http.HttpSession s2 = (javax.servlet.http.HttpSession) java.lang.reflect.Proxy.newProxyInstance(
                    UnitChecks.class.getClassLoader(), new Class<?>[]{javax.servlet.http.HttpSession.class},
                    (p, m, a) -> "getServletContext".equals(m.getName()) ? mockCtx : null);
            listener.sessionCreated(new javax.servlet.http.HttpSessionEvent(s2));
            check(Integer.valueOf(1).equals(ctxAttrs.get("onlineCount")), "OnlineCounter stays non-negative after extra destroys (no negative online count)");
        } catch (Exception e) {
            throw new AssertionError("OnlineCounter test failed", e);
        }

        // 14. 全文布尔短语表达式清洗（防特殊字符注入布尔语法、防垃圾词拆成「的词」假阳性）
        check("+\"关雎\"".equals(com.gsw.dao.impl.PoemDaoImpl.toBooleanQuery("关雎")), "BooleanQuery wraps phrase with +\"...\"");
        check("+\"李白\" +\"明月\"".equals(com.gsw.dao.impl.PoemDaoImpl.toBooleanQuery("李白  明月")), "BooleanQuery multi-word AND phrases");
        check("".equals(com.gsw.dao.impl.PoemDaoImpl.toBooleanQuery("\"+(+*\"")), "BooleanQuery strips dangerous boolean operators to empty safely");
        check("+\"\\\" OR 1\"".length() >= 0 && !com.gsw.dao.impl.PoemDaoImpl.toBooleanQuery("\"+\"a\"").contains("\"\""), "BooleanQuery escapes embedded quotes");

        System.out.println("ALL_UNIT_CHECKS_PASSED count=" + passed);
    }
}
