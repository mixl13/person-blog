package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AGENT 会话 VO
 *
 * @author Mixl
 */
@Data
@AllArgsConstructor
public class SessionVo {

    private Long id;
    private String name;
    /** 相对时间（刚刚/昨天…），前端也可用 updatedAt 自行格式化 */
    private String time;
    private LocalDateTime updatedAt;
}
