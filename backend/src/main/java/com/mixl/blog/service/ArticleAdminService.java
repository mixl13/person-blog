package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.dto.ArticleSaveRequest;
import com.mixl.blog.entity.Article;
import com.mixl.blog.entity.ArticleTag;
import com.mixl.blog.entity.Category;
import com.mixl.blog.entity.Tag;
import com.mixl.blog.mapper.ArticleMapper;
import com.mixl.blog.mapper.ArticleTagMapper;
import com.mixl.blog.mapper.CategoryMapper;
import com.mixl.blog.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章管理服务（写侧）：发布 / 修改 / 删除
 * 分类与标签按名称自动查找或创建
 *
 * @author Mixl
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleAdminService {

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;

    /**
     * 发布/修改文章（editId 为 null 时新增）
     */
    @Transactional(rollbackFor = Exception.class)
    public Long save(ArticleSaveRequest req, Long userId, Long editId) {
        Article article;
        boolean create = editId == null;

        if (create) {
            article = new Article();
            article.setUserId(userId);
            article.setViewCount(0);
            article.setCreatedAt(LocalDateTime.now());
        } else {
            article = articleMapper.selectById(editId);
            if (article == null) {
                throw new BizException(ResultCode.ARTICLE_NOT_FOUND);
            }
            article.setUpdatedAt(LocalDateTime.now());
        }

        article.setTitle(req.title());
        article.setSummary(req.summary());
        article.setContent(req.content());

        int status = req.status() == null ? 1 : req.status();
        article.setStatus(status);
        // 发布/置顶时设置发布时间（已有则保留）
        if ((status == 1 || status == 2) && article.getPublishedAt() == null) {
            article.setPublishedAt(LocalDateTime.now());
        }
        article.setCategoryId(resolveCategoryId(req.category()));

        if (create) {
            articleMapper.insert(article);
        } else {
            articleMapper.updateById(article);
            // 修改时重写标签关联
            articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>()
                    .eq(ArticleTag::getArticleId, article.getId()));
        }
        saveTags(article.getId(), req.tags());
        return article.getId();
    }

    /** 删除文章（含标签关联） */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long userId) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BizException(ResultCode.ARTICLE_NOT_FOUND);
        }
        // TODO 多用户时校验 article.getUserId().equals(userId)
        articleMapper.deleteById(id);
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>()
                .eq(ArticleTag::getArticleId, id));
    }

    /** 分类按名查找，不存在则创建；空分类返回 null */
    private Long resolveCategoryId(String categoryName) {
        if (categoryName == null || categoryName.isBlank()) {
            return null;
        }
        String name = categoryName.trim();
        Category exist = categoryMapper.selectOne(
                new LambdaQueryWrapper<Category>().eq(Category::getName, name));
        if (exist != null) {
            return exist.getId();
        }
        Category c = new Category();
        c.setName(name);
        categoryMapper.insert(c);
        return c.getId();
    }

    /** 标签按名批量关联（不存在则创建） */
    private void saveTags(Long articleId, List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return;
        }
        for (String raw : tagNames) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String name = raw.trim();
            Tag tag = tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, name));
            if (tag == null) {
                tag = new Tag();
                tag.setName(name);
                tagMapper.insert(tag);
            }
            ArticleTag rel = new ArticleTag();
            rel.setArticleId(articleId);
            rel.setTagId(tag.getId());
            articleTagMapper.insert(rel);
        }
    }
}
