package com.gsw.util;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传安全工具：
 * 1. 扩展名 + MIME + 文件魔数三重白名单校验；
 * 2. 严格大小上限（视频默认 80MB），流式写临时文件超限即删；
 * 3. UUID 重命名、按类型/年月分目录、路径越界防护、原子重命名。
 */
public final class UploadUtil {

    public static final long MB = 1024L * 1024L;
    public static final long DEFAULT_MAX_VIDEO_BYTES = 80L * MB;
    public static final long DEFAULT_MAX_AUDIO_BYTES = 30L * MB;
    public static final long DEFAULT_MAX_COVER_BYTES = 5L * MB;

    public static class Rule {
        public final String bizType;
        public final Set<String> exts;
        public final Set<String> mimes;
        public final long maxBytes;
        public final String label;

        public Rule(String bizType, String[] exts, String[] mimes, long maxBytes, String label) {
            this.bizType = bizType;
            this.exts = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(exts)));
            this.mimes = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(mimes)));
            this.maxBytes = maxBytes;
            this.label = label;
        }

        public String maxSizeText() {
            if (maxBytes % MB == 0) return (maxBytes / MB) + "MB";
            return String.format(Locale.ROOT, "%.1fMB", maxBytes / (double) MB);
        }
    }

    public static class SavedFile {
        public final String relativePath;
        public final long sizeBytes;
        public final String mime;
        public final String originalName;

        public SavedFile(String relativePath, long sizeBytes, String mime, String originalName) {
            this.relativePath = relativePath;
            this.sizeBytes = sizeBytes;
            this.mime = mime;
            this.originalName = originalName;
        }
    }

    private UploadUtil() {}

    public static Rule ruleFor(String bizType) {
        if ("VIDEO".equals(bizType)) {
            return new Rule("VIDEO", new String[]{"mp4", "webm"},
                    new String[]{"video/mp4", "video/webm"}, maxBytesConfig("upload.maxVideoMb", DEFAULT_MAX_VIDEO_BYTES), "视频");
        }
        if ("AUDIO".equals(bizType)) {
            return new Rule("AUDIO", new String[]{"mp3", "wav", "m4a"},
                    new String[]{"audio/mpeg", "audio/mp3", "audio/wav", "audio/x-wav", "audio/mp4", "audio/x-m4a"},
                    DEFAULT_MAX_AUDIO_BYTES, "音频");
        }
        if ("COVER".equals(bizType) || "IMAGE".equals(bizType) || "AVATAR".equals(bizType)) {
            return new Rule(bizType, new String[]{"jpg", "jpeg", "png", "webp", "gif"},
                    new String[]{"image/jpeg", "image/png", "image/webp", "image/gif"}, DEFAULT_MAX_COVER_BYTES, "图片");
        }
        throw new IllegalArgumentException("不支持的附件类型：" + bizType);
    }

    public static long maxBytesConfig(String key, long defaultValue) {
        String env = System.getenv("GSW_UPLOAD_MAX_MB");
        if ("upload.maxVideoMb".equals(key) && env != null && !env.trim().isEmpty()) {
            try {
                long mb = Long.parseLong(env.trim());
                if (mb > 0) return mb * MB;
            } catch (NumberFormatException ignored) {}
        }
        try (InputStream in = UploadUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                Properties p = new Properties();
                p.load(in);
                String v = p.getProperty(key);
                if (v != null && !v.trim().isEmpty()) {
                    long mb = Long.parseLong(v.trim());
                    if (mb > 0) return mb * MB;
                }
            }
        } catch (Exception ignored) {
            // 配置读取失败时使用默认上限
        }
        return defaultValue;
    }

    public static String extractExt(String originalName) {
        if (originalName == null) return "";
        String name = originalName.trim();
        // 去掉可能携带的路径部分（IE/部分浏览器会传完整路径）
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return "";
        return name.substring(dot + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    public static String safeOriginalName(String originalName) {
        if (originalName == null) return "未命名文件";
        String name = originalName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[\\r\\n\"<>]", "_");
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    public static void validateMeta(String bizType, String originalName, String contentType, long size) {
        Rule rule = ruleFor(bizType);
        String ext = extractExt(originalName);
        if (ext.isEmpty()) {
            throw new IllegalArgumentException(rule.label + "必须包含扩展名，支持格式：" + String.join("、", rule.exts));
        }
        if (!rule.exts.contains(ext)) {
            throw new IllegalArgumentException("不支持 ." + ext + " 格式，" + rule.label + "仅支持：" + String.join("、", rule.exts));
        }
        if (size <= 0) {
            throw new IllegalArgumentException("上传的" + rule.label + "文件为空");
        }
        if (size > rule.maxBytes) {
            throw new IllegalArgumentException(rule.label + "大小超过上限（最大 " + rule.maxSizeText() + "），当前文件约 "
                    + String.format(Locale.ROOT, "%.1fMB", size / (double) MB) + "，请压缩后重新上传");
        }
        if (contentType != null && !contentType.trim().isEmpty() && !"application/octet-stream".equalsIgnoreCase(contentType.trim())) {
            String base = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
            if (!rule.mimes.contains(base)) {
                throw new IllegalArgumentException("文件 MIME 类型（" + base + "）不在允许的" + rule.label + "类型范围内");
            }
        }
    }

    /** 文件头魔数校验：防止改后缀伪装上传（如 .jsp 改名 .mp4，或 .svg 改名 .png） */
    public static boolean matchMagic(byte[] head, int len, String ext) {
        if (head == null || len <= 0) return false;
        switch (ext) {
            case "mp4":
                return len >= 12 && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p';
            case "webm":
                return len >= 4 && (head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45
                        && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3;
            case "mp3":
                if (len >= 3 && head[0] == 'I' && head[1] == 'D' && head[2] == '3') return true;
                return len >= 2 && (head[0] & 0xFF) == 0xFF && ((head[1] & 0xE0) == 0xE0);
            case "m4a":
                return len >= 12 && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p';
            case "wav":
                return len >= 12 && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                        && head[8] == 'W' && head[9] == 'A' && head[10] == 'V' && head[11] == 'E';
            case "jpg":
            case "jpeg":
                return len >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
            case "png":
                return len >= 8 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G'
                        && (head[4] & 0xFF) == 0x0D && (head[5] & 0xFF) == 0x0A && (head[6] & 0xFF) == 0x1A && (head[7] & 0xFF) == 0x0A;
            case "gif":
                return len >= 6 && head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8';
            case "webp":
                return len >= 12 && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                        && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P';
            default:
                return false;
        }
    }

    public static File uploadRoot() {
        String dir = System.getenv("GSW_UPLOAD_DIR");
        if (dir == null || dir.trim().isEmpty()) {
            try (InputStream in = UploadUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    Properties p = new Properties();
                    p.load(in);
                    String cfg = p.getProperty("upload.dir");
                    if (cfg != null && !cfg.trim().isEmpty()) dir = cfg.trim();
                }
            } catch (Exception ignored) {}
        }
        if (dir == null || dir.trim().isEmpty()) {
            String catalinaBase = System.getProperty("catalina.base");
            if (catalinaBase != null && !catalinaBase.trim().isEmpty()) {
                dir = catalinaBase + File.separator + "gsw-uploads";
            } else {
                dir = System.getProperty("user.dir") + File.separator + "gsw-uploads";
            }
        }
        File root = new File(dir).getAbsoluteFile();
        if (!root.exists() && !root.mkdirs() && !root.exists()) {
            throw new IllegalStateException("无法创建上传目录：" + root.getAbsolutePath());
        }
        return root;
    }

    /** 根据数据库中的相对路径解析物理文件，强制限制在上传根目录内 */
    public static File resolveSafeFile(String relativePath) throws IOException {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            throw new IllegalArgumentException("文件路径为空");
        }
        String clean = relativePath.replace('\\', '/');
        if (clean.contains("..") || clean.startsWith("/") || clean.contains(":")) {
            throw new IllegalArgumentException("非法的文件路径");
        }
        File root = uploadRoot().getCanonicalFile();
        File target = new File(root, clean).getCanonicalFile();
        if (!target.getPath().startsWith(root.getPath() + File.separator)) {
            throw new IllegalArgumentException("文件路径越界");
        }
        return target;
    }

    public static SavedFile saveStream(InputStream input, long declaredSize, String originalName, String contentType, String bizType)
            throws IOException {
        validateMeta(bizType, originalName, contentType, declaredSize <= 0 ? 1 : declaredSize);
        Rule rule = ruleFor(bizType);
        String ext = extractExt(originalName);
        String datePath = new SimpleDateFormat("yyyy/MM", Locale.ROOT).format(new Date());
        String subDir = rule.bizType.toLowerCase(Locale.ROOT) + "/" + datePath;
        File dir = new File(uploadRoot(), subDir);
        if (!dir.exists() && !dir.mkdirs() && !dir.exists()) {
            throw new IOException("无法创建上传子目录");
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativePath = subDir + "/" + filename;
        File target = resolveSafeFile(relativePath);
        File tmp = new File(dir, filename + ".part");

        long total = 0;
        try {
            try (BufferedInputStream in = new BufferedInputStream(input);
                 OutputStream out = new FileOutputStream(tmp)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    total += n;
                    if (total > rule.maxBytes) {
                        throw new IllegalArgumentException(rule.label + "大小超过上限（最大 " + rule.maxSizeText() + "），请压缩后重新上传");
                    }
                }
            }
            if (total <= 0) {
                throw new IllegalArgumentException("上传的" + rule.label + "文件为空");
            }
            byte[] head = new byte[32];
            int readLen;
            try (FileInputStream fis = new FileInputStream(tmp)) {
                readLen = fis.read(head);
            }
            if (!matchMagic(head, readLen, ext)) {
                throw new IllegalArgumentException("文件内容与 ." + ext + " 格式不符，请上传真实有效的" + rule.label + "文件");
            }
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            String mime = normalizeMime(rule, ext);
            return new SavedFile(relativePath, total, mime, safeOriginalName(originalName));
        } catch (Exception e) {
            if (tmp.exists() && !tmp.delete()) tmp.deleteOnExit();
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            if (e instanceof IOException) throw (IOException) e;
            throw new IOException("保存上传文件失败", e);
        }
    }

    private static String normalizeMime(Rule rule, String ext) {
        switch (ext) {
            case "mp4": return "video/mp4";
            case "webm": return "video/webm";
            case "mp3": return "audio/mpeg";
            case "wav": return "audio/wav";
            case "m4a": return "audio/mp4";
            case "png": return "image/png";
            case "gif": return "image/gif";
            case "webp": return "image/webp";
            case "jpg":
            case "jpeg": return "image/jpeg";
            default: return rule.mimes.iterator().next();
        }
    }

    public static boolean deletePhysicalQuietly(String relativePath) {
        try {
            File f = resolveSafeFile(relativePath);
            return !f.exists() || f.delete();
        } catch (Exception e) {
            System.err.println("[Upload] 清理物理文件失败：" + relativePath + " -> " + e.getMessage());
            return false;
        }
    }

    public static String toMediaUrl(long attachmentId) {
        return "/media?id=" + attachmentId;
    }
}
