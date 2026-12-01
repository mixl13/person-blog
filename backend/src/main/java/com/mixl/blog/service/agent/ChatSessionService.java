package com.mixl.blog.service.agent;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.PageResult;
import com.mixl.blog.constant.ChatConstants;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.dto.ChatRequest;
import com.mixl.blog.entity.ChatMessage;
import com.mixl.blog.entity.ChatSession;
import com.mixl.blog.mapper.ChatMessageMapper;
import com.mixl.blog.mapper.ChatSessionMapper;
import com.mixl.blog.vo.MessageVo;
import com.mixl.blog.vo.SessionVo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 会话管理：列表 / 新建 / 删除 / 改名 / 消息分页 / 会话解析
 *
 * @author Mixl
 */
@Service
@RequiredArgsConstructor
public class ChatSessionService {


    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 会话列表（按更新时间倒序） */
    public List<SessionVo> sessions(Long userId) {
        return sessionMapper.selectList(new LambdaQueryWrapper<ChatSession>()
                        .eq(ChatSession::getUserId, userId)
                        .orderByDesc(ChatSession::getUpdatedAt))
                .stream()
                .map(s -> new SessionVo(s.getId(), s.getTitle(),
                        relativeTime(s.getUpdatedAt()), s.getUpdatedAt()))
                .collect(Collectors.toList());
    }

    /** 新建会话 */
    public SessionVo createSession(Long userId, String name) {
        ChatSession s = new ChatSession();
        s.setUserId(userId);
        s.setTitle(name == null || name.isBlank() ? "新会话" : name);
        sessionMapper.insert(s);
        return new SessionVo(s.getId(), s.getTitle(), "刚刚", s.getUpdatedAt());
    }

    /** 删除会话（级联删消息 + 清 Redis 上下文） */
    @Transactional(rollbackFor = Exception.class)
    public void deleteSession(Long id, Long userId) {
        ChatSession s = sessionMapper.selectById(id);
        if (s == null || !s.getUserId().equals(userId)) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        sessionMapper.deleteById(id);
        messageMapper.delete(new LambdaQueryWrapper<ChatMessage>().eq(ChatMessage::getSessionId, id));
        stringRedisTemplate.delete(ChatKeys.ctx(id));
    }

    /** 会话消息列表（正序分页） */
    public PageResult<MessageVo> messages(Long sessionId, Long userId, int page, int size) {
        ChatSession s = sessionMapper.selectById(sessionId);
        if (s == null || !s.getUserId().equals(userId)) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        var p = messageMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size),
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionId, sessionId)
                        .orderByAsc(ChatMessage::getId));

        List<MessageVo> records = p.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageResult.of(records, p.getTotal(), page, size);
    }

    /** 会话重命名 */
    public SessionVo renameSession(Long id, String name, Long userId) {
        ChatSession s = sessionMapper.selectById(id);
        if (s == null || !s.getUserId().equals(userId)) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        String title = name == null || name.isBlank() ? "新会话" : name.trim();
        s.setTitle(title.length() > 30 ? title.substring(0, 30) : title);
        s.setUpdatedAt(LocalDateTime.now());
        sessionMapper.updateById(s);
        return new SessionVo(s.getId(), s.getTitle(), relativeTime(s.getUpdatedAt()), s.getUpdatedAt());
    }

    /**
     * 会话解析：无 sessionId 则以首行摘要自动建会话
     * 游客（userId=null）不建会话，返回 null（不落库）
     */
    public ChatSession resolveSession(Long sessionId, Long userId,
                                      String message, List<ChatRequest.FileRef> files) {
        if (userId == null) {
            return null;
        }
        if (sessionId == null) {
            ChatSession s = new ChatSession();
            s.setUserId(userId);
            s.setTitle(firstLine(message, files));
            sessionMapper.insert(s);
            return s;
        }
        ChatSession s = sessionMapper.selectById(sessionId);
        if (s == null || !s.getUserId().equals(userId)) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        return s;
    }

    /** 会话标题摘要（首行 12 字） */
    public String firstLine(String message, List<ChatRequest.FileRef> files) {
        String src = message != null && !message.isBlank()
                ? message
                : (files.isEmpty() ? "新会话" : files.get(0).name());
        return src.length() > 12 ? src.substring(0, 12) + "…" : src;
    }

    /** 相对时间：刚刚 / N 分钟前 / 昨天 / N 天前 */
    private String relativeTime(LocalDateTime t) {
        if (t == null) return "";
        LocalDateTime now = LocalDateTime.now();
        if (t.toLocalDate().equals(now.toLocalDate())) {
            long minutes = Duration.between(t, now).toMinutes();
            if (minutes < 1) return "刚刚";
            if (minutes < 60) return minutes + " 分钟前";
            return t.format(ChatConstants.TIME_FMT);
        }
        if (t.toLocalDate().equals(now.toLocalDate().minusDays(1))) return "昨天";
        long days = Duration.between(t, now).toDays();
        if (days < 30) return days + " 天前";
        return t.toLocalDate().toString();
    }

    private MessageVo toVo(ChatMessage m) {
        List<MessageVo.ChatRequestFile> files = List.of();
        try {
            if (m.getFiles() != null && !m.getFiles().isBlank() && !"[]".equals(m.getFiles())) {
                files = objectMapper.readValue(m.getFiles(), new TypeReference<>() {
                });
            }
        } catch (Exception ignored) {
        }
        return new MessageVo(
                m.getId(), m.getRole(), m.getContent(), files,
                m.getCreatedAt() == null ? "" : m.getCreatedAt().format(ChatConstants.TIME_FMT)
        );
    }
}
