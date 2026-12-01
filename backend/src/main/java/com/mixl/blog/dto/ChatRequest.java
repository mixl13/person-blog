package com.mixl.blog.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * AGENT 发送消息请求
 *
 * @author Mixl
 */
public record ChatRequest(
        Long sessionId,

        @Size(max = 8000, message = "消息过长")
        String message,

        List<FileRef> files
) {

    /** 附件引用（先上传后引用） */
    public record FileRef(String name, String url) {
    }
}
