package com.mixl.blog.controller;

import com.mixl.blog.common.Result;
import com.mixl.blog.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 首页统计接口
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping
    public Result<Map<String, Object>> stats() {
        return Result.ok(statsService.stats());
    }
}
