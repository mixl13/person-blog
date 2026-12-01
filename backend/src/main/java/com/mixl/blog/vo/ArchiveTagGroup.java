package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 按标签（技术分类）归档 VO
 *
 * @author Mixl
 */
@Data
@AllArgsConstructor
public class ArchiveTagGroup {

    /** 标签名，如 Redis / Java / Spring Boot */
    private String tag;

    private long count;

    private List<Item> articles;

    @Data
    @AllArgsConstructor
    public static class Item {
        private Long id;
        private String title;
        /** yyyy-MM-dd */
        private String date;
    }
}
