package com.mixl.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 计划表 plan
 *
 * @author Mixl
 */
@Data
@TableName("plan")
public class Plan {

    public static final String STATUS_NOT_STARTED = "not_started";
    public static final String STATUS_DOING = "doing";
    public static final String STATUS_DONE = "done";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    private String goal;

    /** 开始日期（前端 yyyy-MM 存为当月 1 日） */
    private LocalDate startDate;

    private LocalDate endDate;

    /** 0~100 */
    private Integer progress;

    /** not_started / doing / done */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
