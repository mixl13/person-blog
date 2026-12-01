package com.mixl.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 文章保存请求（新增/修改）
 *
 * @author Mixl
 */
public record ArticleSaveRequest(
        @NotBlank(message = "标题不能为空") @Size(max = 200, message = "标题最长200字")
        String title,

        @Size(max = 500, message = "摘要最长500字")
        String summary,

        String content,

        String category,

        List<String> tags,

        /** 0 草稿 / 1 发布 / 2 置顶 */
        Integer status
) {
}
