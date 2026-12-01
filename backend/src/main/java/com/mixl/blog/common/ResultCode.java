package com.mixl.blog.common;

import lombok.Getter;

/**
 * 业务错误码（对齐 doc/doc-backend/README.md）
 *
 * @author Mixl
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    SERVER_ERROR(500, "服务器内部错误"),

    // 1xxx 认证
    LOGIN_FAILED(1001, "账号或密码错误"),

    // 2xxx 文章
    ARTICLE_NOT_FOUND(2001, "文章不存在"),

    // 3xxx 计划
    PLAN_NOT_FOUND(3001, "计划不存在"),

    // 4xxx AGENT
    SESSION_NOT_FOUND(4001, "会话不存在"),
    AI_FAILED(4002, "AI 服务调用失败"),

    // 5xxx 文件
    FILE_TYPE_NOT_ALLOWED(5001, "文件类型不支持"),
    FILE_TOO_LARGE(5002, "文件超过大小限制");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
