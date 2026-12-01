package com.mixl.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AGENT 消息表 chat_message
 *
 * @author Mixl
 */
@Data
@TableName("chat_message")
public class ChatMessage {

    public static final String ROLE_USER = "user";
    public static final String ROLE_AI = "ai";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    /** user / ai */
    private String role;

    private String content;

    /** 附件 JSON：[{name,url}] */
    private String files;

    private LocalDateTime createdAt;
}
