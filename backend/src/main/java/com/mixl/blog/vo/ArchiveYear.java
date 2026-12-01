package com.mixl.blog.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 归档分组 VO
 *
 * @author Mixl
 */
@Data
@AllArgsConstructor
public class ArchiveYear {

    private String year;
    private long count;
    private List<Item> items;

    @Data
    @AllArgsConstructor
    public static class Item {
        private Long id;
        /** 如 10月 */
        private String month;
        private String title;
    }
}
