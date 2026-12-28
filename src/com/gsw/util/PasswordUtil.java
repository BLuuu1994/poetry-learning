package com.gsw.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 密码散列：PBKDF2WithHmacSHA256 + 16 字节随机盐 + 100000 次迭代。
 */
public final class PasswordUtil {

    private static final int ITERATIONS = 100000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    private PasswordUtil() {}

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String saltBase64) {
        try {
            byte[] salt = Base64.getDecoder().decode(saltBase64);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (Exception e) {
            throw new IllegalStateException("密码散列失败", e);
        }
    }

    public static boolean verify(String password, String expectedHash, String saltBase64) {
        if (password == null || expectedHash == null || saltBase64 == null) return false;
        String actual = hash(password, saltBase64);
        return MessageDigest.isEqual(actual.getBytes(), expectedHash.getBytes());
    }
}
