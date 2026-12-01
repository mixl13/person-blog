package com.mixl.blog.controller;

import com.mixl.blog.common.OwnerOnly;
import com.mixl.blog.common.Result;
import com.mixl.blog.dto.WorkSaveRequest;
import com.mixl.blog.entity.Work;
import com.mixl.blog.service.WorkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 作品接口：列表公开；增删改与图片上传仅博主
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/works")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;

    /** 作品列表（公开） */
    @GetMapping
    public Result<List<Work>> list() {
        return Result.ok(workService.list());
    }

    /** 新增作品（仅博主） */
    @OwnerOnly
    @PostMapping
    public Result<Work> create(@Valid @RequestBody WorkSaveRequest req) {
        return Result.ok(workService.create(req));
    }

    /** 修改作品（仅博主） */
    @OwnerOnly
    @PutMapping("/{id}")
    public Result<Work> update(@PathVariable Long id, @Valid @RequestBody WorkSaveRequest req) {
        return Result.ok(workService.update(id, req));
    }

    /** 删除作品（仅博主，逻辑删除） */
    @OwnerOnly
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workService.delete(id);
        return Result.ok();
    }

    /** 作品图片上传 OSS（仅博主） */
    @OwnerOnly
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(workService.uploadImage(file));
    }
}
