package com.mixl.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mixl.blog.entity.Work;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作品表 Mapper
 *
 * @author Mixl
 */
@Mapper
public interface WorkMapper extends BaseMapper<Work> {
}
