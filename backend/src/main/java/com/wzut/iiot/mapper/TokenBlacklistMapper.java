package com.wzut.iiot.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TokenBlacklistMapper {

    @Insert("INSERT OR IGNORE INTO sys_token_blacklist(jti, user_id, expired_at) VALUES(#{jti}, #{userId}, #{expiredAt})")
    int insert(@Param("jti") String jti, @Param("userId") Long userId, @Param("expiredAt") String expiredAt);

    @Select("SELECT COUNT(*) FROM sys_token_blacklist WHERE jti = #{jti}")
    int countByJti(String jti);
}
