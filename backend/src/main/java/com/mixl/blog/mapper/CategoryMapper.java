package com.mixl.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mixl.blog.entity.Category;
import org.apache.ibatis.annotations.Mapper;

/**
 * Category Mapper
 *
 * @author Mixl
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
