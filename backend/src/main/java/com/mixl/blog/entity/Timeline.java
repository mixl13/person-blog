package com.mixl.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 关于页时间线表 timeline
 *
 * @author Mixl
 */
@Data
@TableName("timeline")
public class Timeline {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String year;

    private String content;

    private String image;

    /** 越大越靠前 */
    private Integer sort;

    private LocalDateTime createdAt;
}
