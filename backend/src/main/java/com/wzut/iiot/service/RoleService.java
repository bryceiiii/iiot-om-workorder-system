package com.wzut.iiot.service;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.dto.RbacDtos.AssignPermissionsRequest;
import com.wzut.iiot.dto.RbacDtos.RoleSaveRequest;
import com.wzut.iiot.entity.SysPermission;
import com.wzut.iiot.entity.SysRole;
import com.wzut.iiot.mapper.PermissionMapper;
import com.wzut.iiot.mapper.RoleMapper;
import com.wzut.iiot.vo.ViewObjects.PermissionVO;
import com.wzut.iiot.vo.ViewObjects.RoleVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * RBAC 角色与权限配置业务层
 *
 * 涉及的数据库表：sys_role（角色表）、sys_permission（权限表）、sys_role_permission（角色-权限多对多关联表）。
 * 管理员在页面上勾选或取消某个角色的权限并点击保存时，本质上就是更新 sys_role_permission 关联表中的记录。
 */
@Service
public class RoleService {

    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;

    public RoleService(RoleMapper roleMapper, PermissionMapper permissionMapper) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
    }

    public List<RoleVO> listAllRoles() {
        return roleMapper.findAll().stream().map(this::toVO).toList();
    }

    public List<PermissionVO> listAllPermissions() {
        return permissionMapper.findAll().stream().map(this::toPermVO).toList();
    }

    @Transactional
    public RoleVO createRole(RoleSaveRequest req) {
        String code = req.roleCode().trim().toUpperCase();
        if (roleMapper.findByCode(code) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "角色编码已存在: " + code);
        }
        SysRole role = new SysRole();
        role.setRoleCode(code);
        role.setRoleName(req.roleName().trim());
        role.setDescription(req.description() == null ? "" : req.description().trim());
        roleMapper.insert(role);
        return toVO(roleMapper.findById(role.getId()));
    }

    @Transactional
    public RoleVO updateRole(Long id, RoleSaveRequest req) {
        SysRole existing = roleMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "角色不存在");
        }
        String code = req.roleCode().trim().toUpperCase();
        SysRole byCode = roleMapper.findByCode(code);
        if (byCode != null && !byCode.getId().equals(id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "角色编码已被占用");
        }
        existing.setRoleCode(code);
        existing.setRoleName(req.roleName().trim());
        existing.setDescription(req.description() == null ? "" : req.description().trim());
        roleMapper.update(existing);
        return toVO(roleMapper.findById(id));
    }

    @Transactional
    public void deleteRole(Long id) {
        SysRole existing = roleMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "角色不存在");
        }
        if ("ADMIN".equals(existing.getRoleCode())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能删除内置超级管理员角色");
        }
        roleMapper.deleteById(id);
    }

    /**
     * 【答辩亮点：权限动态配置并即时生效】
     * 数据库操作采用“先全量清空旧关联、再批量写入新关联”（且包裹在 @Transactional 事务里保证原子性）：
     * 1. DELETE FROM sys_role_permission WHERE role_id = ?
     * 2. 循环 INSERT INTO sys_role_permission(role_id, perm_id) VALUES(?, ?)
     * 因为 JwtAuthenticationFilter 每次请求都实时查库，所以这里提交事务后，该角色用户的下一次请求立即生效！
     */
    @Transactional
    public RoleVO assignPermissions(Long roleId, AssignPermissionsRequest req) {
        SysRole existing = roleMapper.findById(roleId);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "角色不存在");
        }
        roleMapper.deleteRolePermissions(roleId);
        for (Long permId : req.permissionIds()) {
            roleMapper.insertRolePermission(roleId, permId);
        }
        return toVO(roleMapper.findById(roleId));
    }

    private RoleVO toVO(SysRole role) {
        List<PermissionVO> perms = permissionMapper.findByRoleId(role.getId()).stream()
                .map(this::toPermVO)
                .toList();
        return new RoleVO(role.getId(), role.getRoleCode(), role.getRoleName(),
                role.getDescription(), perms, role.getCreatedAt(), role.getUpdatedAt());
    }

    private PermissionVO toPermVO(SysPermission p) {
        return new PermissionVO(p.getId(), p.getPermCode(), p.getPermName(), p.getModule(), p.getApiPattern());
    }
}
