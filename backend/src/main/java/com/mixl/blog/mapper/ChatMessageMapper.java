package com.mixl.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mixl.blog.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;

/**
 * ChatMessage Mapper
 *
 * @author Mixl
 */
@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
}
