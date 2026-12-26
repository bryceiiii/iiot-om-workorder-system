package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 【答辩核心 SQL 文件】RBAC 权限表 (sys_permission) 数据访问接口
 *
 * 这里最核心的是第 3 个方法 findPermCodesByUserId：
 * 用一条标准的三表 INNER JOIN SQL，把“用户 -> 用户角色表 -> 角色权限表 -> 权限表”串起来，
 * 算出某个用户当前拥有的全部接口级权限（如 device:list, order:create），并通过 DISTINCT 去重
 * （因为一个用户可以拥有多个角色，不同角色可能包含重叠权限）。
 */
@Mapper
public interface PermissionMapper {

    /** 查询系统中全部 18 项接口级权限（供管理员在角色管理页勾选配置） */
    @Select("SELECT * FROM sys_permission ORDER BY id ASC")
    List<SysPermission> findAll();

    /** 查询某个指定角色当前绑定的所有权限（联表 sys_permission + sys_role_permission） */
    @Select("""
            SELECT p.* FROM sys_permission p
            INNER JOIN sys_role_permission rp ON p.id = rp.perm_id
            WHERE rp.role_id = #{roleId}
            ORDER BY p.id ASC
            """)
    List<SysPermission> findByRoleId(Long roleId);

    /**
     * 【RBAC 实时鉴权核心 SQL】根据 user_id 查出该用户当前所有不重复的接口权限编码
     * 联表路径：sys_user_role (找到用户有哪些角色) -> sys_role_permission (找到这些角色有哪些权限) -> sys_permission (取出 perm_code)
     * 每次请求经过 JwtAuthenticationFilter 都会调用此 SQL，所以管理员修改 sys_role_permission 后立即生效！
     */
    @Select("""
            SELECT DISTINCT p.perm_code FROM sys_permission p
            INNER JOIN sys_role_permission rp ON p.id = rp.perm_id
            INNER JOIN sys_user_role ur ON rp.role_id = ur.role_id
            WHERE ur.user_id = #{userId}
            ORDER BY p.perm_code ASC
            """)
    List<String> findPermCodesByUserId(Long userId);
}
