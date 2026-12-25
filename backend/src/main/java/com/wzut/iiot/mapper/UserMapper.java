package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.SysUser;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM sys_user WHERE id = #{id}")
    SysUser findById(Long id);

    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    SysUser findByUsername(String username);

    @Select("SELECT * FROM sys_user WHERE email = #{email}")
    SysUser findByEmail(String email);

    @Select("""
            <script>
            SELECT * FROM sys_user
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (username LIKE '%' || #{keyword} || '%' OR nickname LIKE '%' || #{keyword} || '%')
                </if>
                <if test="status != null">
                    AND status = #{status}
                </if>
            </where>
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<SysUser> findPage(@Param("keyword") String keyword,
                           @Param("status") Integer status,
                           @Param("limit") int limit,
                           @Param("offset") int offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM sys_user
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (username LIKE '%' || #{keyword} || '%' OR nickname LIKE '%' || #{keyword} || '%')
                </if>
                <if test="status != null">
                    AND status = #{status}
                </if>
            </where>
            </script>
            """)
    long countPage(@Param("keyword") String keyword, @Param("status") Integer status);

    @Insert("""
            INSERT INTO sys_user(username, password_hash, nickname, email, status, token_version)
            VALUES(#{username}, #{passwordHash}, #{nickname}, #{email}, #{status}, #{tokenVersion})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysUser user);

    @Update("""
            UPDATE sys_user
            SET nickname = #{nickname}, email = #{email}, status = #{status},
                updated_at = datetime('now', 'localtime')
            WHERE id = #{id}
            """)
    int updateProfile(SysUser user);

    @Update("UPDATE sys_user SET status = #{status}, updated_at = datetime('now', 'localtime') WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("UPDATE sys_user SET password_hash = #{passwordHash}, updated_at = datetime('now', 'localtime') WHERE id = #{id}")
    int updatePasswordHash(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    @Update("UPDATE sys_user SET token_version = token_version + 1, updated_at = datetime('now', 'localtime') WHERE id = #{id}")
    int incrementTokenVersion(Long id);

    @Delete("DELETE FROM sys_user WHERE id = #{id}")
    int deleteById(Long id);

    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int deleteUserRoles(Long userId);

    @Insert("INSERT OR IGNORE INTO sys_user_role(user_id, role_id) VALUES(#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
