package com.mixl.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mixl.blog.entity.Article;
import org.apache.ibatis.annotations.Mapper;

/**
 * Article Mapper
 *
 * @author Mixl
 */
@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
}
