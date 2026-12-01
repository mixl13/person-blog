package com.mixl.blog.controller;

import com.mixl.blog.common.OwnerOnly;
import com.mixl.blog.common.PageResult;
import com.mixl.blog.common.Result;
import com.mixl.blog.dto.ArticleSaveRequest;
import com.mixl.blog.service.ArticleAdminService;
import com.mixl.blog.service.ArticleQueryService;
import com.mixl.blog.vo.ArticleBrief;
import com.mixl.blog.vo.ArticleDetail;
import com.mixl.blog.vo.ArchiveTagGroup;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文章接口（读 → ArticleQueryService，写 → ArticleAdminService）
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleQueryService queryService;
    private final ArticleAdminService adminService;

    /** 文章列表（分页 + 搜索） */
    @GetMapping
    public Result<PageResult<ArticleBrief>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String tag) {
        return Result.ok(queryService.list(page, size, keyword, category, tag));
    }

    /** 最新文章 */
    @GetMapping("/latest")
    public Result<List<ArticleBrief>> latest(@RequestParam(defaultValue = "3") int limit) {
        return Result.ok(queryService.latest(limit));
    }

    /** 文章详情（含上下篇） */
    @GetMapping("/{id}")
    public Result<ArticleDetail> detail(@PathVariable Long id) {
        return Result.ok(queryService.detail(id));
    }

    /** 归档（按年分组） */
    @GetMapping("/archive")
    public Result<List<ArchiveTagGroup>> archive() {
        return Result.ok(queryService.archiveByTag());
    }

    /** 发布文章（仅博主） */
    @OwnerOnly
    @PostMapping
    public Result<Long> save(@RequestBody ArticleSaveRequest req, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.ok(adminService.save(req, userId, null));
    }

    /** 修改文章（仅博主） */
    @OwnerOnly
    @PutMapping("/{id}")
    public Result<Long> update(@PathVariable Long id, @RequestBody ArticleSaveRequest req,
                               HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.ok(adminService.save(req, userId, id));
    }

    /** 删除文章（仅博主） */
    @OwnerOnly
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        adminService.delete(id, userId);
        return Result.ok();
    }
}
