package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 文章简要 VO（列表/最新）
 *
 * @author Mixl
 */
@Data
@AllArgsConstructor
public class ArticleBrief {

    private Long id;
    private String title;
    private String summary;
    private String category;
    private List<String> tags;
    /** yyyy-MM-dd */
    private String date;
    private Integer viewCount;
}
