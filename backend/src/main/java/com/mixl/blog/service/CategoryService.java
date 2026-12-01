package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.entity.Article;
import com.mixl.blog.entity.ArticleTag;
import com.mixl.blog.entity.Category;
import com.mixl.blog.entity.Tag;
import com.mixl.blog.mapper.ArticleMapper;
import com.mixl.blog.mapper.ArticleTagMapper;
import com.mixl.blog.mapper.CategoryMapper;
import com.mixl.blog.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 分类 / 标签服务
 *
 * @author Mixl
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleMapper articleMapper;
    private final ArticleTagMapper articleTagMapper;

    /** 分类列表（含文章数） */
    public List<Map<String, Object>> categories() {
        return categoryMapper.selectList(null).stream().map(c -> {
            long count = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, 1)
                    .eq(Article::getCategoryId, c.getId()));
            return Map.<String, Object>of(
                    "id", c.getId(),
                    "name", c.getName(),
                    "articleCount", count);
        }).collect(Collectors.toList());
    }

    /** 标签列表（含文章数）：关联表一次取回内存聚合，避免 77 次逐标签查询 */
    public List<Map<String, Object>> tags() {
        List<Tag> tags = tagMapper.selectList(null);
        List<ArticleTag> rels = articleTagMapper.selectList(null);
        // tagId → 关联的文章 id 集合（与原实现同样按 distinct 文章数计）
        Map<Long, java.util.Set<Long>> artsByTag = new java.util.HashMap<>();
        for (ArticleTag r : rels) {
            artsByTag.computeIfAbsent(r.getTagId(), k -> new java.util.HashSet<>()).add(r.getArticleId());
        }
        return tags.stream().map(t -> {
            long count = artsByTag.getOrDefault(t.getId(), java.util.Set.of()).size();
            return Map.<String, Object>of(
                    "id", t.getId(),
                    "name", t.getName(),
                    "articleCount", count);
        }).collect(Collectors.toList());
    }
}
