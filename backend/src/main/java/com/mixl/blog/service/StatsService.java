package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.entity.Article;
import com.mixl.blog.entity.Category;
import com.mixl.blog.entity.Plan;
import com.mixl.blog.mapper.ArticleMapper;
import com.mixl.blog.mapper.CategoryMapper;
import com.mixl.blog.mapper.PlanMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 首页统计服务
 *
 * @author Mixl
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private final ArticleMapper articleMapper;
    private final PlanMapper planMapper;
    private final CategoryMapper categoryMapper;

    public Map<String, Object> stats() {
        Map<String, Object> data = new HashMap<>();
        data.put("articleCount", articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getStatus, 1)));
        data.put("planCount", planMapper.selectCount(null));

        // 归档年数：发布文章涉及的不同年份
        Long yearCount = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, 1)
                        .select(Article::getPublishedAt))
                .stream()
                .map(Article::getPublishedAt)
                .filter(d -> d != null)
                .map(d -> d.getYear())
                .distinct()
                .count();
        data.put("archiveYearCount", yearCount);
        data.put("categoryCount", categoryMapper.selectCount(null));
        return data;
    }
}
