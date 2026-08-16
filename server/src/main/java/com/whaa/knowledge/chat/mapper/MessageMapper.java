package com.whaa.knowledge.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.whaa.knowledge.chat.pojo.ChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<ChatMessage> {
}
