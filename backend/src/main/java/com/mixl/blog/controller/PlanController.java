package com.mixl.blog.controller;

import com.mixl.blog.common.OwnerOnly;
import com.mixl.blog.common.Result;
import com.mixl.blog.dto.PlanSaveRequest;
import com.mixl.blog.dto.PlanUpdateRequest;
import com.mixl.blog.service.PlanService;
import com.mixl.blog.vo.PlanVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 计划接口（无删除）
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    /** 计划列表（status 筛选 / limit 预览） */
    @GetMapping
    public Result<List<PlanVo>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer limit) {
        return Result.ok(planService.list(status, limit));
    }

    /** 新建计划（仅博主） */
    @OwnerOnly
    @PostMapping
    public Result<PlanVo> create(@Valid @RequestBody PlanSaveRequest req,
                                 HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.ok(planService.create(req, userId));
    }

    /** 更新计划（含进度，仅博主） */
    @OwnerOnly
    @PutMapping("/{id}")
    public Result<PlanVo> update(@PathVariable Long id, @RequestBody PlanUpdateRequest req) {
        return Result.ok(planService.update(id, req));
    }
}
