package com.mixl.blog.controller;

import com.mixl.blog.common.Result;
import com.mixl.blog.dto.LoginRequest;
import com.mixl.blog.service.AuthService;
import com.mixl.blog.util.TokenUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证接口
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 登录 */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    /** 退出登录 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        authService.logout(TokenUtil.extract(request.getHeader("Authorization")));
        return Result.ok();
    }

    /** 当前登录用户 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest request) {
        return Result.ok(authService.me(TokenUtil.currentUserId(request)));
    }
}
