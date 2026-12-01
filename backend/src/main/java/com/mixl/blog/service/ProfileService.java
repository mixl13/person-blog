package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.entity.SysUser;
import com.mixl.blog.entity.Timeline;
import com.mixl.blog.mapper.SysUserMapper;
import com.mixl.blog.mapper.TimelineMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人资料 + 时间线服务
 *
 * @author Mixl
 */
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final SysUserMapper userMapper;
    private final TimelineMapper timelineMapper;

    /** 个人资料（首页名片/关于页/导航头像） */
    public Map<String, Object> get() {
        // 博主账号：id=1（个人博客单作者）
        SysUser user = userMapper.selectById(1L);
        Map<String, Object> data = new HashMap<>();
        if (user != null) {
            data.put("name", user.getNickname());
            data.put("intro", user.getIntro());
            data.put("email", user.getEmail());
            data.put("github", user.getGithub());
            data.put("avatar", user.getAvatar());
            data.put("aboutAvatar", user.getAboutAvatar());
        }
        data.put("blogTitle", configValue("blog_title", "Mixl的博客"));
        data.put("blogSubtitle", "记录技术实践、读书思考与日常复盘。");
        return data;
    }

    /** 更新资料（TODO 登录用户校验为博主） */
    public void update(Map<String, String> body) {
        // TODO 实现字段更新 + 删缓存 blog:user:{id}
    }

    /** 时间线（sort 降序） */
    public List<Timeline> timeline() {
        return timelineMapper.selectList(new LambdaQueryWrapper<Timeline>()
                .orderByDesc(Timeline::getSort)
                .orderByDesc(Timeline::getId));
    }

    private String configValue(String key, String def) {
        // 简单兜底：site_config 在 ConfigService 中有完整实现，这里避免循环依赖
        return def;
    }
}
