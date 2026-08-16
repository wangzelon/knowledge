package com.whaa.knowledge.auth.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import org.apache.ibatis.annotations.Mapper;
import com.whaa.knowledge.auth.pojo.SysUser;
@Mapper public interface UserMapper extends BaseMapper<SysUser> {}
