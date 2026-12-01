package com.mixl.blog.controller;

import com.mixl.blog.common.PageResult;
import com.mixl.blog.common.Result;
import com.mixl.blog.dto.ChatRequest;
import com.mixl.blog.service.agent.ChatService;
import com.mixl.blog.service.agent.ChatSessionService;
import com.mixl.blog.service.agent.TrialService;
import com.mixl.blog.vo.MessageVo;
import com.mixl.blog.vo.SessionVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * AGENT 接口：会话 + AI 对话 + 附件 + 体验状态
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final ChatSessionService sessionService;
    private final ChatService chatService;
    private final TrialService trialService;

    /** 会话列表 */
    @GetMapping("/sessions")
    public Result<List<SessionVo>> sessions(HttpServletRequest request) {
        return Result.ok(sessionService.sessions(userId(request)));
    }

    /** 新建会话 */
    @PostMapping("/sessions")
    public Result<SessionVo> createSession(@RequestBody(required = false) Map<String, String> body,
                                           HttpServletRequest request) {
        String name = body == null ? null : body.get("name");
        return Result.ok(sessionService.createSession(userId(request), name));
    }

    /** 删除会话 */
    @DeleteMapping("/sessions/{id}")
    public Result<Void> deleteSession(@PathVariable Long id, HttpServletRequest request) {
        sessionService.deleteSession(id, userId(request));
        return Result.ok();
    }

    /** 会话重命名 */
    @PutMapping("/sessions/{id}")
    public Result<SessionVo> renameSession(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, String> body,
                                           HttpServletRequest request) {
        String name = body == null ? null : body.get("name");
        return Result.ok(sessionService.renameSession(id, name, userId(request)));
    }

    /** 会话消息列表 */
    @GetMapping("/sessions/{id}/messages")
    public Result<PageResult<MessageVo>> messages(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size,
            HttpServletRequest request) {
        return Result.ok(sessionService.messages(id, userId(request), page, size));
    }

    /** AI 对话（SSE 流式：delta 逐字 / done 完成 / error 失败） */
    @PostMapping("/chat/stream")
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter chatStream(
            @Valid @RequestBody ChatRequest req, HttpServletRequest request) {
        return chatService.chatStream(req, userId(request), clientIp(request));
    }

    /**
     * 体验状态查询（游客可调）：
     * mode=owner 博主（无限）；mode=trial 体验模式（remaining 剩余轮次 / limit 上限）
     */
    @GetMapping("/trial")
    public Result<Map<String, Object>> trial(HttpServletRequest request) {
        return Result.ok(trialService.trialStatus(userId(request), clientIp(request)));
    }

    /**
     * 附件上传：校验 → 传阿里云 OSS → 登记 file_upload
     */
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") org.springframework.web.multipart.MultipartFile file,
                                              HttpServletRequest request) {
        return Result.ok(chatService.uploadFile(file, userId(request)));
    }

    private Long userId(HttpServletRequest request) {
        return (Long) request.getAttribute("currentUserId");
    }

    /** 客户端 IP：优先 X-Forwarded-For 首段，否则取 remoteAddr（游客轮次计数维度） */
    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            String first = xff.split(",")[0].trim();
            if (!first.isEmpty()) return first;
        }
        return request.getRemoteAddr();
    }
}
