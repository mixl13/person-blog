package com.mixl.blog.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mixl.blog.common.PageResult;
import com.mixl.blog.service.ArticleQueryService;
import com.mixl.blog.vo.ArticleBrief;
import com.mixl.blog.vo.ArticleDetail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 大模型工具：文章查询（所有登录用户可用，只读）
 *
 * @author Mixl
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleQueryTools {

    private final ArticleQueryService articleQueryService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool(description = """
            查询博客文章。两种用法：
            1) 传 id：查询单篇文章详情（含 HTML 正文）；
            2) 不传 id：按关键词搜索已发布文章列表（匹配标题和摘要），keyword 为空则返回最新文章。
            返回 JSON。""")
    public String queryArticles(
            @ToolParam(description = "文章 ID，传了则查单篇详情", required = false) Long id,
            @ToolParam(description = "搜索关键词，匹配标题和摘要", required = false) String keyword,
            @ToolParam(description = "列表返回条数，默认 10，最大 50", required = false) Integer limit) {
        try {
            if (id != null) {
                ArticleDetail d = articleQueryService.detail(id);
                return objectMapper.writeValueAsString(Map.of(
                        "found", true,
                        "article", d));
            }
            int size = limit == null ? 10 : Math.min(Math.max(limit, 1), 50);
            PageResult<ArticleBrief> page = articleQueryService.list(1, size, keyword, null, null);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("total", page.getTotal());
            data.put("articles", page.getRecords());
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.warn("queryArticles 失败", e);
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("found", false);
            err.put("error", "查询失败：" + e.getMessage());
            try {
                return objectMapper.writeValueAsString(err);
            } catch (Exception ex) {
                return "{\"found\":false,\"error\":\"internal\"}";
            }
        }
    }
}
