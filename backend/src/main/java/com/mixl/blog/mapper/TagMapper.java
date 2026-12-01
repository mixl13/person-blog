package com.mixl.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mixl.blog.entity.Tag;
import org.apache.ibatis.annotations.Mapper;

/**
 * Tag Mapper
 *
 * @author Mixl
 */
@Mapper
public interface TagMapper extends BaseMapper<Tag> {
}
