package com.mixl.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 新建计划请求
 *
 * @author Mixl
 */
public record PlanSaveRequest(
        @NotBlank(message = "计划标题不能为空") String title,

        String goal,

        /** yyyy-MM */
        @NotBlank(message = "开始时间不能为空") String start,

        /** yyyy-MM */
        @NotBlank(message = "结束时间不能为空") String end,

        Integer progress,

        String status
) {
}
