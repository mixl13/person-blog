package com.mixl.blog.service.agent;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mixl.blog.entity.ChatMessage;
import com.mixl.blog.mapper.ChatMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 对话上下文记忆：Redis 优先，未命中回源 MySQL 最近 N 轮并回填
 *
 * @author Mixl
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMemoryService {

    private final ChatMessageMapper messageMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${blog.chat-context-rounds:20}")
    private int contextRounds;

    /**
     * 读取上下文记忆
     *
     * @param key       上下文 Redis Key（登录=会话 key，游客=IP key）
     * @param sessionId 会话 ID；游客为 null 时无 MySQL 历史，直接返回空
     */
    public List<org.springframework.ai.chat.messages.Message> load(String key, Long sessionId) {
        List<String> raw = stringRedisTemplate.opsForList().range(key, 0, -1);

        // 回源 MySQL：查最近 2N 条（N 轮），倒序取出后转正序
        if (raw == null || raw.isEmpty()) {
            if (sessionId == null) {
                return List.of();
            }
            var page = messageMapper.selectPage(
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, contextRounds * 2),
                    new LambdaQueryWrapper<ChatMessage>()
                            .eq(ChatMessage::getSessionId, sessionId)
                            .orderByDesc(ChatMessage::getId));
            List<ChatMessage> rows = new ArrayList<>(page.getRecords());
            if (rows.isEmpty()) {
                return List.of();
            }
            Collections.reverse(rows);

            List<org.springframework.ai.chat.messages.Message> msgs = new ArrayList<>();
            for (ChatMessage m : rows) {
                msgs.add(toAiMessage(m.getRole(), m.getContent()));
                try {
                    stringRedisTemplate.opsForList().rightPush(key, jsonOf(m.getRole(), m.getContent()));
                } catch (Exception e) {
                    log.warn("上下文回填失败: {}", e.getMessage());
                }
            }
            try {
                stringRedisTemplate.expire(key, Duration.ofHours(24));
            } catch (Exception e) {
                log.warn("上下文过期设置失败: {}", e.getMessage());
            }
            return msgs;
        }

        List<org.springframework.ai.chat.messages.Message> msgs = new ArrayList<>();
        for (String json : raw) {
            try {
                Map<String, String> m = objectMapper.readValue(json, new TypeReference<>() {
                });
                String role = m.get("role");
                String content = m.get("content");
                if (role == null || content == null) continue;
                msgs.add(toAiMessage(role, content));
            } catch (Exception e) {
                log.warn("上下文反序列化失败: {}", e.getMessage());
            }
        }
        return msgs;
    }

    /** 追加上下文并 LTrim 保留最近 N 轮 */
    public void append(String key, String userContent, String reply) {
        try {
            stringRedisTemplate.opsForList().rightPush(key, jsonOf("user", userContent));
            stringRedisTemplate.opsForList().rightPush(key, jsonOf("ai", reply));
            long max = (long) contextRounds * 2;
            stringRedisTemplate.opsForList().trim(key, -max, -1);
            stringRedisTemplate.expire(key, Duration.ofHours(24));
        } catch (Exception e) {
            log.warn("上下文写入失败: {}", e.getMessage());
        }
    }

    /** DB 角色 → Spring AI 消息 */
    private org.springframework.ai.chat.messages.Message toAiMessage(String role, String content) {
        return ChatMessage.ROLE_USER.equals(role)
                ? new org.springframework.ai.chat.messages.UserMessage(content)
                : new org.springframework.ai.chat.messages.AssistantMessage(content);
    }

    private String jsonOf(String role, String content) {
        try {
            return objectMapper.writeValueAsString(Map.of("role", role, "content", content));
        } catch (Exception e) {
            return "{\"role\":\"" + role + "\",\"content\":\"\"}";
        }
    }
}
