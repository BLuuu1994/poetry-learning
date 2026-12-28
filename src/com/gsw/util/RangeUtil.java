package com.gsw.util;

/**
 * HTTP Range 解析工具：支持单区间请求（bytes=start-end / start- / -suffix）。
 * 返回 [start, end]（闭区间）；无有效 Range 时返回 null；非法/不可满足区间抛 IllegalArgumentException（由调用方返回 416）。
 */
public final class RangeUtil {
    private RangeUtil() {}

    public static long[] parse(String rangeHeader, long fileSize) {
        if (rangeHeader == null || rangeHeader.trim().isEmpty() || fileSize <= 0) return null;
        String h = rangeHeader.trim();
        if (!h.startsWith("bytes=")) return null;
        String spec = h.substring(6).trim();
        if (spec.contains(",")) return null; // 多区间退化为完整响应，避免复杂 multipart/byteranges 实现
        int dash = spec.indexOf('-');
        if (dash < 0) throw new IllegalArgumentException("Range 格式错误");
        String left = spec.substring(0, dash).trim();
        String right = spec.substring(dash + 1).trim();
        long start;
        long end;
        try {
            if (left.isEmpty()) {
                long suffix = Long.parseLong(right);
                if (suffix <= 0) throw new IllegalArgumentException("suffix 必须大于 0");
                start = Math.max(0, fileSize - suffix);
                end = fileSize - 1;
            } else {
                start = Long.parseLong(left);
                if (start < 0) throw new IllegalArgumentException("start 不能为负");
                if (right.isEmpty()) {
                    end = fileSize - 1;
                } else {
                    end = Long.parseLong(right);
                    if (end < start) throw new IllegalArgumentException("end 小于 start");
                    if (end >= fileSize) end = fileSize - 1;
                }
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Range 数值非法", e);
        }
        if (start >= fileSize) {
            throw new IllegalArgumentException("Range 起点超出文件大小");
        }
        return new long[]{start, end};
    }
}
