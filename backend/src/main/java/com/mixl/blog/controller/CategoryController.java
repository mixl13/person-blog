package com.mixl.blog.controller;

import com.mixl.blog.common.Result;
import com.mixl.blog.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 分类 / 标签接口
 *
 * @author Mixl
 */
@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /** 分类列表 */
    @GetMapping("/api/categories")
    public Result<List<Map<String, Object>>> categories() {
        return Result.ok(categoryService.categories());
    }

    /** 标签列表 */
    @GetMapping("/api/tags")
    public Result<List<Map<String, Object>>> tags() {
        return Result.ok(categoryService.tags());
    }
}
