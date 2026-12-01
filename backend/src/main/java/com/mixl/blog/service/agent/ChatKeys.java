package com.mixl.blog.service.agent;

import com.mixl.blog.entity.ChatSession;

/**
 * AGENT 相关 Redis Key 统一生成（会话锁 / 上下文记忆 / 体验计数）
 * 所有 key 拼接收敛于此，避免散落各处
 *
 * @author Mixl
 */
public final class ChatKeys {

    private ChatKeys() {
    }

    /** 会话上下文 Key（登录用户，可回源 MySQL） */
    public static String ctx(Long sessionId) {
        return "blog:chat:ctx:" + sessionId;
    }

    /** 游客上下文 Key（仅 Redis，不落 MySQL） */
    public static String trialCtx(String ip) {
        return "blog:chat:ctx:trial:" + ip(ip);
    }

    /** 体验轮次计数 Key：登录按 userId，游客按 IP */
    public static String trial(Long userId, String ip) {
        return userId != null
                ? "blog:agent:trial:u:" + userId
                : "blog:agent:trial:ip:" + ip(ip);
    }

    /** 同会话并发锁 Key：有会话按 sessionId，游客按 IP */
    public static String lock(ChatSession session, String ip) {
        return session != null
                ? "blog:chat:lock:" + session.getId()
                : "blog:chat:lock:trial:" + ip(ip);
    }

    /** 上下文 Key：有会话按 sessionId，游客按 IP */
    public static String ctxOf(ChatSession session, String ip) {
        return session != null ? ctx(session.getId()) : trialCtx(ip);
    }

    /** IP 归一化（空值兜底） */
    public static String ip(String ip) {
        return ip == null || ip.isBlank() ? "unknown" : ip;
    }
}
