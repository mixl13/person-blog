package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 文章详情 VO（含上下篇）
 *
 * @author Mixl
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticleDetail {

    private Long id;
    private String title;
    private String summary;
    private String content;
    private String category;
    private List<String> tags;
    private String date;
    private Integer viewCount;

    /** 上一篇（列表中前一篇） */
    private PrevNext prev;
    /** 下一篇 */
    private PrevNext next;

    @Data
    @AllArgsConstructor
    public static class PrevNext {
        private Long id;
        private String title;
    }
}
