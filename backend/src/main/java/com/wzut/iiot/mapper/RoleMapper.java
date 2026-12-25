package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.SysRole;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface RoleMapper {

    @Select("SELECT * FROM sys_role ORDER BY id ASC")
    List<SysRole> findAll();

    @Select("SELECT * FROM sys_role WHERE id = #{id}")
    SysRole findById(Long id);

    @Select("SELECT * FROM sys_role WHERE role_code = #{roleCode}")
    SysRole findByCode(String roleCode);

    @Select("""
            SELECT r.* FROM sys_role r
            INNER JOIN sys_user_role ur ON r.id = ur.role_id
            WHERE ur.user_id = #{userId}
            ORDER BY r.id ASC
            """)
    List<SysRole> findRolesByUserId(Long userId);

    @Insert("INSERT INTO sys_role(role_code, role_name, description) VALUES(#{roleCode}, #{roleName}, #{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysRole role);

    @Update("""
            UPDATE sys_role
            SET role_code = #{roleCode}, role_name = #{roleName}, description = #{description},
                updated_at = datetime('now', 'localtime')
            WHERE id = #{id}
            """)
    int update(SysRole role);

    @Delete("DELETE FROM sys_role WHERE id = #{id}")
    int deleteById(Long id);

    @Delete("DELETE FROM sys_role_permission WHERE role_id = #{roleId}")
    int deleteRolePermissions(Long roleId);

    @Insert("INSERT OR IGNORE INTO sys_role_permission(role_id, perm_id) VALUES(#{roleId}, #{permId})")
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permId") Long permId);
}
