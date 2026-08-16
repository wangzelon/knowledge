package com.whaa.knowledge.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.whaa.knowledge.chat.pojo.ChatSession;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SessionMapper extends BaseMapper<ChatSession> {
}
