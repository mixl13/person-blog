package com.mixl.blog.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mixl.blog.dto.ArticleSaveRequest;
import com.mixl.blog.service.ArticleAdminService;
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
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 大模型工具：文章添加 / 修改（仅博主 mixl 可挂载使用）
 * 是否挂载由 ChatPromptFactory 按当前登录用户身份决定
 *
 * @author Mixl
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleManageTools {

    /** 个人博客单作者（sys_user id = 1），工具代其操作文章 */
    private static final long OWNER_ID = 1L;

    private final ArticleAdminService articleAdminService;
    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 添加 ====================

    @Tool(description = """
            添加并发布一篇新博客文章。
            title 必填；content 是 HTML 格式的正文；category 分类不存在时会自动创建；tags 为逗号分隔的标签。
            成功返回文章 ID。""")
    public String addArticle(
            @ToolParam(description = "文章标题") String title,
            @ToolParam(description = "文章摘要，一两句话概括") String summary,
            @ToolParam(description = "HTML 格式的正文内容") String content,
            @ToolParam(description = "分类名，如：技术、随笔") String category,
            @ToolParam(description = "标签，逗号分隔，如：Redis,缓存", required = false) String tags) {
        try {
            if (title == null || title.isBlank()) {
                return errorJson("标题不能为空");
            }
            ArticleSaveRequest req = new ArticleSaveRequest(
                    title.trim(),
                    summary == null ? "" : summary.trim(),
                    content == null ? "" : content,
                    category,
                    splitTags(tags),
                    1);
            Long id = articleAdminService.save(req, OWNER_ID, null);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("success", true);
            data.put("id", id);
            data.put("message", "文章《" + title.trim() + "》发布成功");
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("addArticle 失败", e);
            return errorJson("发布失败：" + e.getMessage());
        }
    }

    // ==================== 修改 ====================

    @Tool(description = """
            修改已有文章。只传需要变更的字段，不传的字段保持原值不变。
            例如只改标题就只传 id 和 title；要改标签就传逗号分隔的 tags。
            status：0 草稿 / 1 发布 / 2 置顶，不传保持原状态。""")
    public String updateArticle(
            @ToolParam(description = "要修改的文章 ID") Long id,
            @ToolParam(description = "新标题", required = false) String title,
            @ToolParam(description = "新摘要", required = false) String summary,
            @ToolParam(description = "新 HTML 正文", required = false) String content,
            @ToolParam(description = "新分类名", required = false) String category,
            @ToolParam(description = "新标签，逗号分隔（会整体替换原标签）", required = false) String tags,
            @ToolParam(description = "状态：0草稿/1发布/2置顶", required = false) Integer status) {
        try {
            if (id == null) {
                return errorJson("缺少文章 ID");
            }
            Article exist = articleMapper.selectById(id);
            if (exist == null) {
                return errorJson("文章不存在，ID=" + id);
            }

            // 未传字段沿用原值
            String cat = category;
            if (cat == null && exist.getCategoryId() != null) {
                Category c = categoryMapper.selectById(exist.getCategoryId());
                cat = c == null ? null : c.getName();
            }
            List<String> tagList;
            if (tags == null) {
                tagList = originalTags(id);
            } else {
                tagList = splitTags(tags);
            }

            ArticleSaveRequest req = new ArticleSaveRequest(
                    title != null && !title.isBlank() ? title.trim() : exist.getTitle(),
                    summary != null ? summary : exist.getSummary(),
                    content != null ? content : exist.getContent(),
                    cat,
                    tagList,
                    status != null ? status : exist.getStatus());
            articleAdminService.save(req, OWNER_ID, id);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("success", true);
            data.put("id", id);
            data.put("message", "文章修改成功");
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("updateArticle 失败", e);
            return errorJson("修改失败：" + e.getMessage());
        }
    }

    // ==================== 内部 ====================

    /** 统一错误返回（安全转义） */
    private String errorJson(String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("success", false);
        data.put("error", message == null ? "未知错误" : message);
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return "{\"success\":false,\"error\":\"internal\"}";
        }
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return null;
        }
        return Arrays.stream(tags.split("[,，、]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    /** 文章原标签名列表 */
    private List<String> originalTags(Long articleId) {
        List<ArticleTag> rels = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        if (rels.isEmpty()) {
            return null;
        }
        List<Long> tagIds = rels.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
        return tagMapper.selectBatchIds(tagIds).stream()
                .map(Tag::getName)
                .collect(Collectors.toList());
    }
}
