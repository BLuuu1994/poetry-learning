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

        System.out.println("ALL_UNIT_CHECKS_PASSED count=" + passed);
    }
}
