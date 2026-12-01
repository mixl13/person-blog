package com.mixl.blog.dto;

/**
 * 更新计划请求（可只传改动字段）
 *
 * @author Mixl
 */
public record PlanUpdateRequest(
        String title,
        String goal,
        String start,
        String end,
        Integer progress,
        String status
) {
}
