package com.mixl.blog.util;

import com.mixl.blog.entity.SysUser;
import com.mixl.blog.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 用户身份判定（博主 = username = mixl）
 * 鉴权拦截器与 AGENT 提示词工厂共用，权限判定单一来源
 *
 * @author Mixl
 */
@Component
@RequiredArgsConstructor
public class UserRoles {

    /** 博主登录名 */
    private static final String OWNER_USERNAME = "mixl";

    private final SysUserMapper sysUserMapper;

    /** 是否博主；查询失败按非博主处理（fail-closed） */
    public boolean isOwner(Long userId) {
        if (userId == null) {
            return false;
        }
        try {
            SysUser u = sysUserMapper.selectById(userId);
            return u != null && OWNER_USERNAME.equalsIgnoreCase(u.getUsername());
        } catch (Exception e) {
            return false;
        }
    }
}
