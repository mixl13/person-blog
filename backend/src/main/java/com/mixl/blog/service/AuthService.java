package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.dto.LoginRequest;
import com.mixl.blog.entity.SysUser;
import com.mixl.blog.mapper.SysUserMapper;
import com.mixl.blog.util.PasswordUtil;
import com.mixl.blog.util.TokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证服务
 *
 * @author Mixl
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${blog.token-expire-seconds:604800}")
    private long tokenExpireSeconds;

    /**
     * 登录：校验用户名密码（BCrypt）→ 签发 Token 写入 Redis
     * 存量明文密码在登录成功后透明升级为 BCrypt 哈希
     */
    public Map<String, Object> login(LoginRequest req) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.username()));
        if (user == null || !PasswordUtil.matches(req.password(), user.getPassword())) {
            throw new BizException(ResultCode.LOGIN_FAILED);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ResultCode.FORBIDDEN, "账号已停用");
        }

        // 存量明文 → 登录成功即升级为 BCrypt（透明迁移）
        if (!PasswordUtil.isEncoded(user.getPassword())) {
            user.setPassword(PasswordUtil.encode(req.password()));
            userMapper.updateById(user);
        }

        String token = TokenUtil.generate();
        stringRedisTemplate.opsForValue().set(
                TokenUtil.cacheKey(token),
                String.valueOf(user.getId()),
                Duration.ofSeconds(tokenExpireSeconds));

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("expireIn", tokenExpireSeconds);
        data.put("user", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "nickname", user.getNickname() == null ? user.getUsername() : user.getNickname(),
                "avatar", user.getAvatar() == null ? "" : user.getAvatar()
        ));
        return data;
    }

    /** 退出登录：删除 Token */
    public void logout(String token) {
        if (token != null) {
            stringRedisTemplate.delete(TokenUtil.cacheKey(token));
        }
    }

    /** 当前用户信息 */
    public Map<String, Object> me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("nickname", user.getNickname());
        data.put("avatar", user.getAvatar());
        return data;
    }
}
