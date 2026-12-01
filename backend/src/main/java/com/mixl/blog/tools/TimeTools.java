package com.mixl.blog.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * 大模型工具：获取当前时间（所有身份可用——只读查询，无副作用）
 *
 * @author Mixl
 */
@Slf4j
@Component
public class TimeTools {

    private static final DateTimeFormatter FMT = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss EEEE", Locale.CHINA);

    @Tool(description = """
            getCurrentTime：获取服务器当前日期时间（北京时间，Asia/Shanghai）。
            这是获取真实时间的唯一途径：只要用户问到现在几点、今天几号、星期几、日期、时间相关问题，
            必须调用本工具，严禁凭空编造或根据对话历史推算时间。
            返回格式如：当前时间：2026-11-29 10:30:00 星期六。""")
    public String getCurrentTime() {
        String now = LocalDateTime.now(ZoneId.of("Asia/Shanghai")).format(FMT);
        log.info("TimeTools.getCurrentTime 被调用 → {}", now);
        return "当前时间：" + now;
    }
}
