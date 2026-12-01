package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 计划 VO
 *
 * @author Mixl
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlanVo {

    private Long id;
    private String title;
    private String goal;
    /** yyyy-MM */
    private String start;
    /** yyyy-MM */
    private String end;
    private Integer progress;
    /** not_started / doing / done */
    private String status;
}
