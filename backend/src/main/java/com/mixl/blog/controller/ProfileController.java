package com.mixl.blog.controller;

import com.mixl.blog.common.OwnerOnly;
import com.mixl.blog.common.Result;
import com.mixl.blog.entity.Timeline;
import com.mixl.blog.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 个人资料 + 时间线接口
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    /** 获取个人资料 */
    @GetMapping
    public Result<Map<String, Object>> get() {
        return Result.ok(profileService.get());
    }

    /** 更新个人资料（仅博主） */
    @OwnerOnly
    @PutMapping
    public Result<Void> update(@RequestBody Map<String, String> body) {
        profileService.update(body);
        return Result.ok();
    }

    /** 时间线 */
    @GetMapping("/timeline")
    public Result<List<Timeline>> timeline() {
        return Result.ok(profileService.timeline());
    }
}
