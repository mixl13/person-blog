package com.mixl.blog.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码工具：BCrypt 哈希与校验
 * <p>
 * 存量数据兼容：库中仍为明文（无 $2 前缀）的密码按等值比对，
 * 登录成功后由服务层透明升级为 BCrypt 哈希。
 *
 * @author Mixl
 */
public final class PasswordUtil {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordUtil() {
    }

    /** 生成 BCrypt 哈希（自带随机盐） */
    public static String encode(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    /**
     * 校验密码：
     * - 已是 BCrypt 哈希（$2a$/$2b$/$2y$）→ BCrypt 比对
     * - 存量明文 → 等值比对（迁移期兼容，登录成功后升级）
     */
    public static boolean matches(String rawPassword, String stored) {
        if (rawPassword == null || stored == null) {
            return false;
        }
        if (isEncoded(stored)) {
            return ENCODER.matches(rawPassword, stored);
        }
        return rawPassword.equals(stored);
    }

    /** 存储值是否已是 BCrypt 哈希 */
    public static boolean isEncoded(String stored) {
        if (stored == null || stored.length() < 4) {
            return false;
        }
        return stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$");
    }
}
