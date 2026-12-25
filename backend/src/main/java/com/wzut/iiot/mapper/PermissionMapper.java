package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PermissionMapper {

    @Select("SELECT * FROM sys_permission ORDER BY id ASC")
    List<SysPermission> findAll();

    @Select("""
            SELECT p.* FROM sys_permission p
            INNER JOIN sys_role_permission rp ON p.id = rp.perm_id
            WHERE rp.role_id = #{roleId}
            ORDER BY p.id ASC
            """)
    List<SysPermission> findByRoleId(Long roleId);

    @Select("""
            SELECT DISTINCT p.perm_code FROM sys_permission p
            INNER JOIN sys_role_permission rp ON p.id = rp.perm_id
            INNER JOIN sys_user_role ur ON rp.role_id = ur.role_id
            WHERE ur.user_id = #{userId}
            ORDER BY p.perm_code ASC
            """)
    List<String> findPermCodesByUserId(Long userId);
}
