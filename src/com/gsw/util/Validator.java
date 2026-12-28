package com.gsw.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 注册与常用表单服务端校验器（纯函数，不依赖 Servlet，可直接单元测试）。
 * 前端 HTML5 required/maxlength 仅作体验优化，所有规则在此服务端强制兜底。
 */
public final class Validator {

    private static final Pattern USERNAME_RE = Pattern.compile("^[A-Za-z0-9_]{4,20}$");
    private static final Pattern EMAIL_RE = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Set<String> STAGES = new HashSet<>(Arrays.asList("小学", "初中", "高中", "成人"));
    private static final Set<String> EDITIONS = new HashSet<>(Arrays.asList("部编版", "人教版", "苏教版", "北师大版", "其他"));

    private Validator() {}

    public static String requireUsername(String username) {
        String u = username == null ? "" : username.trim();
        if (!USERNAME_RE.matcher(u).matches()) {
            throw new IllegalArgumentException("用户名需为 4–20 位字母、数字或下划线");
        }
        return u;
    }

    public static void requirePassword(String password, String confirmPassword) {
        if (password == null || password.length() < 8 || password.length() > 64
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")
                || password.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("密码需为 8–64 位且同时包含字母与数字，不能包含空格");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }
    }

    public static String cleanNicknameLength(String nickname, String fallbackUsername) {
        String n = nickname == null ? "" : nickname.trim();
        if (n.isEmpty()) return fallbackUsername;
        if (n.length() > 20) {
            throw new IllegalArgumentException("昵称长度不能超过 20 个字符");
        }
        for (int i = 0; i < n.length(); i++) {
            if (Character.isISOControl(n.charAt(i))) {
                throw new IllegalArgumentException("昵称不能包含控制字符");
            }
        }
        return n;
    }

    public static String normalizeEmail(String email) {
        String e = email == null ? "" : email.trim();
        if (e.isEmpty()) return null;
        if (e.length() > 100 || !EMAIL_RE.matcher(e).matches()) {
            throw new IllegalArgumentException("邮箱格式不正确，请检查后重试");
        }
        return e;
    }

    public static String normalizeStage(String stage) {
        String s = stage == null || stage.trim().isEmpty() ? "初中" : stage.trim();
        if (!STAGES.contains(s)) {
            throw new IllegalArgumentException("学段只能选择：小学、初中、高中或成人");
        }
        return s;
    }

    public static String normalizeEdition(String edition) {
        String s = edition == null || edition.trim().isEmpty() ? "部编版" : edition.trim();
        if (!EDITIONS.contains(s)) {
            throw new IllegalArgumentException("教材版本不在允许范围内");
        }
        return s;
    }

    public static String normalizeStudyGoalLength(String studyGoal) {
        String g = studyGoal == null ? "" : studyGoal.trim();
        if (g.length() > 300) {
            throw new IllegalArgumentException("学习目标长度不能超过 300 字");
        }
        return g.isEmpty() ? null : g;
    }

    public static void requireAgree(boolean agreed) {
        if (!agreed) {
            throw new IllegalArgumentException("请先勾选并同意《用户协议》与《内容声明》后再注册");
        }
    }
}
