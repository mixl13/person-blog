package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.PageResult;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.entity.Article;
import com.mixl.blog.entity.ArticleTag;
import com.mixl.blog.entity.Category;
import com.mixl.blog.entity.Tag;
import com.mixl.blog.mapper.ArticleMapper;
import com.mixl.blog.mapper.ArticleTagMapper;
import com.mixl.blog.mapper.CategoryMapper;
import com.mixl.blog.mapper.TagMapper;
import com.mixl.blog.vo.ArticleBrief;
import com.mixl.blog.vo.ArticleDetail;
import com.mixl.blog.vo.ArchiveTagGroup;
import com.mixl.blog.vo.ArchiveYear;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 文章查询服务（只读）：列表 / 详情 / 最新 / 归档
 * <p>
 * 性能约定：标签与分类一律「批量预取 + 内存组装」，
 * 单次请求 SQL 数与文章数无关（远程库 RTT 下避免 N+1）。
 *
 * @author Mixl
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleQueryService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MM");

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;

    /** 文章列表（分页 + 关键词/分类/标签筛选） */
    public PageResult<ArticleBrief> list(int page, int size, String keyword, String category, String tag) {
        LambdaQueryWrapper<Article> qw = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1);
        // 关键词：标题 OR 摘要（仅在有值时拼嵌套条件，避免空 OR 语法错误）
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Article::getTitle, kw)
                    .or()
                    .like(Article::getSummary, kw));
        }
        qw.orderByDesc(Article::getPublishedAt);

        // 分类/标签过滤在查询后处理（骨架实现，量大后改联表 SQL）
        Page<Article> p = articleMapper.selectPage(new Page<>(page, size), qw);
        List<Article> rows = p.getRecords();

        // 批量预取：分类 1 次 + 标签 2 次（与页大小无关）
        Map<Long, String> catMap = loadCategories();
        Map<Long, List<String>> tagMap = batchTagNames(idsOf(rows));

        List<ArticleBrief> records = rows.stream()
                .map(a -> toBrief(a, catMap, tagMap))
                .filter(b -> category == null || category.isEmpty() || category.equals(b.getCategory()))
                .filter(b -> tag == null || tag.isEmpty() || b.getTags().contains(tag))
                .collect(Collectors.toList());

        return PageResult.of(records, p.getTotal(), page, size);
    }

    /** 最新文章 */
    public List<ArticleBrief> latest(int limit) {
        List<Article> rows = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getPublishedAt)
                .last("LIMIT " + Math.max(1, limit)));
        Map<Long, String> catMap = loadCategories();
        Map<Long, List<String>> tagMap = batchTagNames(idsOf(rows));
        return rows.stream().map(a -> toBrief(a, catMap, tagMap)).collect(Collectors.toList());
    }

    /**
     * 文章详情（含上下篇 + 浏览量+1）
     */
    public ArticleDetail detail(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null || article.getStatus() == null || article.getStatus() == 0) {
            throw new BizException(ResultCode.ARTICLE_NOT_FOUND);
        }

        // 浏览量 +1（TODO 高频时改为 Redis 计数异步落库）
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        articleMapper.updateById(article);

        // 上下篇：各一条 LIMIT 查询，不取全量列表
        Article prev = null;
        Article next = null;
        if (article.getPublishedAt() != null) {
            prev = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, 1)
                    .lt(Article::getPublishedAt, article.getPublishedAt())
                    .orderByDesc(Article::getPublishedAt)
                    .last("LIMIT 1"));
            next = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, 1)
                    .gt(Article::getPublishedAt, article.getPublishedAt())
                    .orderByAsc(Article::getPublishedAt)
                    .last("LIMIT 1"));
        }

        ArticleDetail detail = new ArticleDetail();
        detail.setId(article.getId());
        detail.setTitle(article.getTitle());
        detail.setSummary(article.getSummary());
        detail.setContent(article.getContent());
        detail.setCategory(categoryName(article.getCategoryId()));
        detail.setTags(batchTagNames(List.of(id)).getOrDefault(id, Collections.emptyList()));
        detail.setDate(article.getPublishedAt() == null ? "" : article.getPublishedAt().format(DATE_FMT));
        detail.setViewCount(article.getViewCount());

        if (prev != null) {
            detail.setPrev(new ArticleDetail.PrevNext(prev.getId(), prev.getTitle()));
        }
        if (next != null) {
            detail.setNext(new ArticleDetail.PrevNext(next.getId(), next.getTitle()));
        }
        return detail;
    }

    /** 归档：按年分组 */
    public List<ArchiveYear> archive() {
        List<Article> list = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getPublishedAt));

        Map<String, List<Article>> byYear = list.stream()
                .filter(a -> a.getPublishedAt() != null)
                .collect(Collectors.groupingBy(
                        a -> String.valueOf(a.getPublishedAt().getYear()),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<ArchiveYear> result = new ArrayList<>();
        byYear.forEach((year, items) -> {
            List<ArchiveYear.Item> vos = items.stream()
                    .map(a -> new ArchiveYear.Item(
                            a.getId(),
                            Integer.parseInt(MONTH_FMT.format(a.getPublishedAt())) + "月",
                            a.getTitle()))
                    .collect(Collectors.toList());
            result.add(new ArchiveYear(year, vos.size(), vos));
        });
        return result;
    }

    /**
     * 归档：按标签（技术分类）分组
     * 一篇文章可属多个标签，会在各组中重复出现；无标签文章归入「其他」
     */
    public List<ArchiveTagGroup> archiveByTag() {
        List<Article> list = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getPublishedAt));

        // 标签一次批量取（原实现逐篇查询，42 篇 → 84 条 SQL）
        Map<Long, List<String>> tagMap = batchTagNames(idsOf(list));

        Map<String, List<ArchiveTagGroup.Item>> byTag = new LinkedHashMap<>();
        List<ArchiveTagGroup.Item> untagged = new ArrayList<>();

        for (Article a : list) {
            ArchiveTagGroup.Item item = new ArchiveTagGroup.Item(
                    a.getId(),
                    a.getTitle(),
                    a.getPublishedAt() == null ? "" : a.getPublishedAt().format(DATE_FMT));
            List<String> tags = tagMap.getOrDefault(a.getId(), Collections.emptyList());
            if (tags.isEmpty()) {
                untagged.add(item);
                continue;
            }
            for (String t : tags) {
                byTag.computeIfAbsent(t, k -> new ArrayList<>()).add(item);
            }
        }

        List<ArchiveTagGroup> result = new ArrayList<>();
        byTag.forEach((tag, items) -> result.add(new ArchiveTagGroup(tag, items.size(), items)));
        // 文章多的分类排前面
        result.sort((x, y) -> Long.compare(y.getCount(), x.getCount()));
        if (!untagged.isEmpty()) {
            result.add(new ArchiveTagGroup("其他", untagged.size(), untagged));
        }
        return result;
    }

    // ---------- 批量预取与内部转换 ----------

    private List<Long> idsOf(List<Article> rows) {
        return rows.stream().map(Article::getId).collect(Collectors.toList());
    }

    /** 一次查出全部分类：id → name */
    private Map<Long, String> loadCategories() {
        return categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
    }

    /**
     * 批量取标签：2 条 SQL（关联表 in 查询 + 标签表 in 查询），
     * 返回 articleId → [tagName]
     */
    private Map<Long, List<String>> batchTagNames(Collection<Long> articleIds) {
        if (articleIds == null || articleIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ArticleTag> rels = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getArticleId, articleIds));
        if (rels.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> tagIds = rels.stream().map(ArticleTag::getTagId).distinct().collect(Collectors.toList());
        Map<Long, String> tagNameById = tagMapper.selectBatchIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));

        Map<Long, List<String>> result = new HashMap<>();
        for (ArticleTag r : rels) {
            String name = tagNameById.get(r.getTagId());
            if (name != null) {
                result.computeIfAbsent(r.getArticleId(), k -> new ArrayList<>()).add(name);
            }
        }
        return result;
    }

    private ArticleBrief toBrief(Article a, Map<Long, String> catMap, Map<Long, List<String>> tagMap) {
        String catName = a.getCategoryId() == null ? "" : catMap.getOrDefault(a.getCategoryId(), "");
        return new ArticleBrief(
                a.getId(),
                a.getTitle(),
                a.getSummary(),
                catName,
                tagMap.getOrDefault(a.getId(), Collections.emptyList()),
                a.getPublishedAt() == null ? "" : a.getPublishedAt().format(DATE_FMT),
                a.getViewCount() == null ? 0 : a.getViewCount()
        );
    }

    private String categoryName(Long categoryId) {
        if (categoryId == null) {
            return "";
        }
        Category c = categoryMapper.selectById(categoryId);
        return c == null ? "" : c.getName();
    }
}
