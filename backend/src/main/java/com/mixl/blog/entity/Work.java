package com.mixl.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 作品表 work（作品画廊）
 *
 * @author Mixl
 */
@Data
@TableName("work")
public class Work {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 作品标题 */
    private String title;

    /** 作品介绍 */
    private String description;

    /** 展示时间（如 2026） */
    private String year;

    /** 标签，英文逗号分隔 */
    private String tags;

    /** 外链地址 */
    private String link;

    /** 外链按钮文案 */
    private String linkLabel;

    /** 图片 URL，JSON 数组字符串 */
    private String images;

    /** 排序（升序） */
    private Integer sort;

    /** 逻辑删除 0/1（全局 logic-delete-field） */
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
