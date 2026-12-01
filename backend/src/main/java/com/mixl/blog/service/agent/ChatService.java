package com.mixl.blog.service.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mixl.blog.constant.ChatConstants;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.dto.ChatRequest;
import com.mixl.blog.entity.ChatMessage;
import com.mixl.blog.entity.ChatSession;
import com.mixl.blog.entity.FileUpload;
import com.mixl.blog.mapper.ChatMessageMapper;
import com.mixl.blog.mapper.ChatSessionMapper;
import com.mixl.blog.mapper.FileUploadMapper;
import com.mixl.blog.service.DocTextExtractor;
import com.mixl.blog.service.OssService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 对话编排：非流式 / SSE 流式 + 附件上传
 * 体验模式轮次、上下文、提示词与工具分别委托 TrialService / ChatMemoryService / ChatPromptFactory
 *
 * @author Mixl
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {


    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final FileUploadMapper fileUploadMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ChatClient chatClient;
    private final OssService ossService;
    private final DocTextExtractor docTextExtractor;
    private final ChatSessionService sessionService;
    private final TrialService trialService;
    private final ChatMemoryService memoryService;
    private final ChatPromptFactory promptFactory;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 流式对话 ====================

    /**
     * 流式对话：SSE 逐字输出（delta/done/error 三类事件）
     * 落库与上下文更新在流完成回调中执行（不能用 @Transactional 包全程）
     * 体验模式：20 轮上限，超限不调模型直接回固定话术；done 事件附带 trialRemaining/trialExhausted
     */
    public SseEmitter chatStream(ChatRequest req, Long userId, String ip) {
        String message = req.message() == null ? "" : req.message().trim();
        List<ChatRequest.FileRef> files = req.files() == null ? List.of() : req.files();
        if (message.isEmpty() && files.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "消息不能为空");
        }

        boolean trial = !promptFactory.isOwner(userId);

        // 1. 会话（游客不落库 → session 为 null）
        ChatSession session = sessionService.resolveSession(req.sessionId(), userId, message, files);

        // 2. 同会话并发锁（游客按 IP）
        String lockKey = ChatKeys.lock(session, ip);
        Boolean locked = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", Duration.ofSeconds(10));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BizException(ResultCode.BAD_REQUEST, "上一条回复生成中，请稍候");
        }

        // 3. 体验轮次：INCR，超过上限则固定话术（不调大模型）
        // final：供流完成 lambda 捕获
        final boolean exhausted;
        final long remaining;
        if (trial) {
            long used = trialService.incr(userId, ip);
            remaining = Math.max(0, ChatConstants.TRIAL_LIMIT - used);
            exhausted = used > ChatConstants.TRIAL_LIMIT;
        } else {
            remaining = -1;
            exhausted = false;
        }

        // 4. 用户消息落库（游客跳过）
        String userContent = buildUserContent(message, files);
        if (session != null) {
            ChatMessage userMsg = new ChatMessage();
            userMsg.setSessionId(session.getId());
            userMsg.setRole(ChatMessage.ROLE_USER);
            userMsg.setContent(message);
            userMsg.setFiles(toJson(files));
            messageMapper.insert(userMsg);
        }

        // 5. 上下文（登录=会话 key 可回源 MySQL；游客=IP key 仅 Redis）
        String ctxKey = ChatKeys.ctxOf(session, ip);
        List<org.springframework.ai.chat.messages.Message> history =
                memoryService.load(ctxKey, session == null ? null : session.getId());

        SseEmitter emitter = new SseEmitter(180_000L);

        // 6. 体验超限：不订阅模型，直接回固定话术
        if (exhausted) {
            try {
                safeSend(emitter, "delta", Map.of("text", ChatConstants.TRIAL_END_MSG));
                Long messageId = null;
                if (session != null) {
                    ChatMessage aiMsg = new ChatMessage();
                    aiMsg.setSessionId(session.getId());
                    aiMsg.setRole(ChatMessage.ROLE_AI);
                    aiMsg.setContent(ChatConstants.TRIAL_END_MSG);
                    aiMsg.setFiles("[]");
                    messageMapper.insert(aiMsg);
                    messageId = aiMsg.getId();

                    if ("新会话".equals(session.getTitle())) {
                        session.setTitle(sessionService.firstLine(message, files));
                    }
                    sessionMapper.updateById(session);
                }
                Map<String, Object> done = new HashMap<>();
                done.put("sessionId", session == null ? null : session.getId());
                done.put("messageId", messageId);
                done.put("time", LocalDateTime.now().format(ChatConstants.TIME_FMT));
                done.put("trialRemaining", 0);
                done.put("trialExhausted", true);
                safeSend(emitter, "done", done);
            } finally {
                stringRedisTemplate.delete(lockKey);
                safeComplete(emitter);
            }
            return emitter;
        }

        // 7. 订阅 Spring AI 流
        StringBuilder replyBuf = new StringBuilder();
        AtomicBoolean clientGone = new AtomicBoolean(false);

        Flux<String> flux;
        try {
            var spec = chatClient.prompt()
                    .system(s -> s.text(promptFactory.systemPrompt(promptFactory.isOwner(userId))))
                    .messages(history)
                    .user(userContent)
                    .tools(promptFactory.toolsFor(userId));
            flux = spec.stream().content();
        } catch (Exception e) {
            log.error("Spring AI 初始化失败", e);
            stringRedisTemplate.delete(lockKey);
            safeSend(emitter, "error", Map.of("message", "AI 服务暂不可用"));
            safeComplete(emitter);
            return emitter;
        }

        flux.subscribe(
                token -> {
                    if (token == null || token.isEmpty()) return;
                    replyBuf.append(token);
                    if (!clientGone.get()) {
                        try {
                            emitter.send(SseEmitter.event().name("delta").data(Map.of("text", token)));
                        } catch (Exception e) {
                            // 客户端断开：继续生成并落库，只是不再推送
                            clientGone.set(true);
                        }
                    }
                },
                err -> {
                    log.error("流式生成失败", err);
                    stringRedisTemplate.delete(lockKey);
                    safeSend(emitter, "error", Map.of("message", "生成失败，请稍后重试"));
                    safeComplete(emitter);
                },
                () -> {
                    try {
                        String reply = replyBuf.toString().trim();
                        if (reply.isEmpty()) {
                            throw new IllegalStateException("模型返回为空");
                        }

                        // AI 消息落库 + 记忆写入 + 会话命名（游客跳过落库）
                        Long messageId = null;
                        if (session != null) {
                            ChatMessage aiMsg = new ChatMessage();
                            aiMsg.setSessionId(session.getId());
                            aiMsg.setRole(ChatMessage.ROLE_AI);
                            aiMsg.setContent(reply);
                            aiMsg.setFiles("[]");
                            messageMapper.insert(aiMsg);
                            messageId = aiMsg.getId();

                            if ("新会话".equals(session.getTitle())) {
                                session.setTitle(sessionService.firstLine(message, files));
                            }
                            sessionMapper.updateById(session);
                        }

                        memoryService.append(ctxKey, userContent, reply);

                        Map<String, Object> done = new HashMap<>();
                        done.put("sessionId", session == null ? null : session.getId());
                        done.put("messageId", messageId);
                        done.put("time", LocalDateTime.now().format(ChatConstants.TIME_FMT));
                        if (trial) {
                            done.put("trialRemaining", remaining);
                            done.put("trialExhausted", false);
                        }
                        safeSend(emitter, "done", done);
                    } catch (Exception e) {
                        log.error("回复落库失败", e);
                        safeSend(emitter, "error", Map.of("message", "回复保存失败，请重试"));
                    } finally {
                        stringRedisTemplate.delete(lockKey);
                        safeComplete(emitter);
                    }
                });

        emitter.onTimeout(() -> {
            stringRedisTemplate.delete(lockKey);
            safeComplete(emitter);
        });
        return emitter;
    }

    // ==================== 附件上传 ====================

    /** 上传到 OSS 并登记 file_upload */
    public Map<String, Object> uploadFile(org.springframework.web.multipart.MultipartFile file, Long userId) {
        Map<String, Object> data = ossService.upload(file);

        FileUpload record = new FileUpload();
        record.setUserId(userId);
        record.setOriginalName((String) data.get("name"));
        record.setStoredName((String) data.get("key"));
        record.setPath((String) data.get("url"));
        record.setSize((Long) data.get("size"));
        record.setExt((String) data.get("ext"));
        record.setCreatedAt(LocalDateTime.now());
        fileUploadMapper.insert(record);

        data.put("id", record.getId());
        return data;
    }

    // ==================== 内部 ====================

    private void safeSend(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (Exception ignored) {
            // 客户端已断开
        }
    }

    private void safeComplete(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ignored) {
        }
    }

    /**
     * 构造注入 Prompt 的用户内容（含附件引用）
     * txt/md/pdf/doc/docx：从 OSS 拉取并抽取正文（限 5MB、截断 4000 字）注入，
     *   AI 可直接阅读内容分析；解析失败自动降级为仅附链接；
     * 图片等其它类型：仅附链接与文件名
     */
    private String buildUserContent(String message, List<ChatRequest.FileRef> files) {
        if (files.isEmpty()) return message;
        Set<String> readable = Set.of("txt", "md", "pdf", "doc", "docx");
        StringBuilder sb = new StringBuilder(message == null ? "" : message);
        for (ChatRequest.FileRef f : files) {
            sb.append("\n附件[").append(f.name()).append("](").append(f.url()).append(")");
            String ext = "";
            int i = f.name() == null ? -1 : f.name().lastIndexOf('.');
            if (i >= 0) ext = f.name().substring(i + 1).toLowerCase(Locale.ROOT);
            if (readable.contains(ext) && f.url() != null && !f.url().isBlank()) {
                byte[] bytes = ossService.fetchBytes(f.url(), 5 * 1024 * 1024);
                String text = docTextExtractor.extract(bytes, ext);
                if (text != null && !text.isBlank()) {
                    if (text.length() > 4000) {
                        text = text.substring(0, 4000) + "\n…(内容过长已截断)";
                    }
                    sb.append("\n<附件内容>\n").append(text).append("\n</附件内容>");
                }
            }
        }
        return sb.toString().trim();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }
}
