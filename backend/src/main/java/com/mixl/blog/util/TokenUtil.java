package com.mixl.blog.util;

import jakarta.servlet.http.HttpServletRequest;

import java.util.UUID;

/**
 * Token 工具：生成 / 解析 / Redis Key
 *
 * @author Mixl
 */
public final class TokenUtil {

    /** 请求属性：当前登录用户 ID */
    public static final String USER_ID_ATTR = "currentUserId";

    private TokenUtil() {
    }

    /** 生成 UUID Token */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** 从 Authorization 头解析 Token（支持 Bearer 前缀与裸 Token） */
    public static String extract(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        if (header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return header.trim();
    }

    /** Redis Key：blog:auth:token:{token} */
    public static String cacheKey(String token) {
        return "blog:auth:token:" + token;
    }

    /** 从请求中取当前登录用户 ID */
    public static Long currentUserId(HttpServletRequest request) {
        Object v = request.getAttribute(USER_ID_ATTR);
        return v == null ? null : (Long) v;
    }
}
