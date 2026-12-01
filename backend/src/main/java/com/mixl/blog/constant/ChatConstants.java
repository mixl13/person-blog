package com.mixl.blog.constant;

import java.time.Duration;
import java.time.format.DateTimeFormatter;

/**
 * AGENT 对话相关业务常量（体验轮次 / 固定话术 / 时间格式）
 * 统一存放，避免散落各 Service
 *
 * @author Mixl
 */
public final class ChatConstants {

    private ChatConstants() {
    }

    /** 体验模式轮次上限（登录非 mixl 按 userId、游客按 IP 计数） */
    public static final int TRIAL_LIMIT = 20;

    /** 体验时间结束固定话术（超限后不调大模型，直接返回） */
    public static final String TRIAL_END_MSG = "体验时间结束，请向 Mixl 申请体验时间或权限。";

    /** 体验计数 / 游客上下文有效期 */
    public static final Duration TRIAL_TTL = Duration.ofHours(24);

    /** 消息时间格式（HH:mm） */
    public static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
}
