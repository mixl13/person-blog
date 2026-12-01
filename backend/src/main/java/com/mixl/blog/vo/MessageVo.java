package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * AGENT 消息 VO
 *
 * @author Mixl
 */
@Data
@AllArgsConstructor
public class MessageVo {

    private Long id;
    /** user / ai */
    private String role;
    private String content;
    private List<ChatRequestFile> files;
    /** HH:mm */
    private String time;

    /** 附件（与 dto.ChatRequest.FileRef 结构一致，避免耦合） */
    public record ChatRequestFile(String name, String url) {
    }
}
