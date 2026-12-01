package com.mixl.blog.service.agent;

import com.mixl.blog.constant.ChatConstants;
import com.mixl.blog.util.UserRoles;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 体验模式：20 轮上限计数与状态查询
 * 登录非 mixl 按 userId 计数、游客按 IP 计数（常量见 constant.ChatConstants）
 *
 * @author Mixl
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TrialService {

    private final StringRedisTemplate stringRedisTemplate;
    private final UserRoles userRoles;

    /**
     * 体验状态查询：mode=owner 博主（无限）/ mode=trial 体验模式（剩余轮次）
     */
    public Map<String, Object> trialStatus(Long userId, String ip) {
        Map<String, Object> m = new HashMap<>();
        m.put("limit", ChatConstants.TRIAL_LIMIT);
        if (userRoles.isOwner(userId)) {
            m.put("mode", "owner");
            m.put("remaining", -1);
            return m;
        }
        long used = 0;
        try {
            String v = stringRedisTemplate.opsForValue().get(ChatKeys.trial(userId, ip));
            if (v != null) used = Long.parseLong(v);
        } catch (Exception e) {
            log.warn("体验轮次读取失败: {}", e.getMessage());
        }
        m.put("mode", "trial");
        m.put("remaining", Math.max(0, ChatConstants.TRIAL_LIMIT - used));
        return m;
    }

    /** 体验轮次 +1（首次设置 TTL），返回累计次数 */
    public long incr(Long userId, String ip) {
        try {
            String key = ChatKeys.trial(userId, ip);
            Long n = stringRedisTemplate.opsForValue().increment(key);
            if (n != null && n == 1L) {
                stringRedisTemplate.expire(key, ChatConstants.TRIAL_TTL);
            }
            return n == null ? 0 : n;
        } catch (Exception e) {
            log.warn("体验轮次计数失败: {}", e.getMessage());
            return 0;
        }
    }
}
