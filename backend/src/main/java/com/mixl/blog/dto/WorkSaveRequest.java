package com.mixl.blog.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 作品新增 / 修改入参
 *
 * @author Mixl
 */
@Data
public class WorkSaveRequest {

    @NotBlank(message = "作品标题不能为空")
    private String title;

    /** 作品介绍 */
    private String description;

    /** 展示时间（如 2026） */
    private String year;

    /** 标签（前端传数组，逗号分隔存储） */
    private List<String> tags = new ArrayList<>();

    /** 外链地址 */
    private String link;

    /** 外链按钮文案 */
    private String linkLabel;

    /** 图片 URL 列表（本地静态或 OSS） */
    private List<String> images = new ArrayList<>();

    /** 排序（升序，缺省 0） */
    private Integer sort;
}
