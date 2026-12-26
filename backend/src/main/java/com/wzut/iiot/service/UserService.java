package com.wzut.iiot.service;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.dto.RbacDtos.AssignRolesRequest;
import com.wzut.iiot.dto.RbacDtos.UserCreateRequest;
import com.wzut.iiot.dto.RbacDtos.UserUpdateRequest;
import com.wzut.iiot.entity.SysRole;
import com.wzut.iiot.entity.SysUser;
import com.wzut.iiot.mapper.RoleMapper;
import com.wzut.iiot.mapper.UserMapper;
import com.wzut.iiot.vo.ViewObjects.RoleSimpleVO;
import com.wzut.iiot.vo.ViewObjects.UserVO;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * RBAC 用户管理业务层（操作 sys_user 与 sys_user_role 两张表）
 *
 * 关键数据库设计亮点：
 * 1. 支持单用户多角色：assignRoles 先清空 sys_user_role 中该用户的旧记录，再批量插入新的多条 (user_id, role_id)；
 * 2. 禁用即刻踢下线：updateStatus 把 status 设为 0 时，同步让 token_version + 1，使该用户手里的旧 JWT 立刻失效返回 401；
 * 3. 返回数据一律转成 UserVO，绝不把 sys_user.password_hash 返回前端。
 */
@Service
public class UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, RoleMapper roleMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResult<UserVO> listPage(String keyword, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<UserVO> records = userMapper.findPage(keyword, status, safeSize, offset)
                .stream()
                .map(this::toVO)
                .toList();
        long total = userMapper.countPage(keyword, status);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public UserVO getById(Long id) {
        SysUser user = userMapper.findById(id);
        if (user == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return toVO(user);
    }

    @Transactional
    public UserVO create(UserCreateRequest req) {
        String username = req.username().trim();
        if (userMapper.findByUsername(username) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
        String email = (req.email() == null || req.email().isBlank()) ? null : req.email().trim();
        if (email != null && userMapper.findByEmail(email) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "邮箱已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password())); // BCrypt 加盐哈希存储
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? username : req.nickname().trim());
        user.setEmail(email);
        user.setStatus(1);
        user.setTokenVersion(1);
        userMapper.insert(user);

        // 若管理员指定了多角色则按指定写入 sys_user_role，否则默认分配最低权限角色 OPERATOR
        if (req.roleIds() != null && !req.roleIds().isEmpty()) {
            for (Long roleId : req.roleIds()) {
                if (roleMapper.findById(roleId) == null) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "角色 ID 不存在: " + roleId);
                }
                userMapper.insertUserRole(user.getId(), roleId);
            }
        } else {
            SysRole defaultRole = roleMapper.findByCode("OPERATOR");
            if (defaultRole != null) {
                userMapper.insertUserRole(user.getId(), defaultRole.getId());
            }
        }
        return toVO(userMapper.findById(user.getId()));
    }

    @Transactional
    public UserVO update(Long id, UserUpdateRequest req) {
        SysUser existing = userMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        if (req.nickname() != null) {
            existing.setNickname(req.nickname().trim());
        }
        if (req.email() != null) {
            String email = req.email().isBlank() ? null : req.email().trim();
            if (email != null) {
                SysUser other = userMapper.findByEmail(email);
                if (other != null && !other.getId().equals(id)) {
                    throw new BusinessException(HttpStatus.CONFLICT, "邮箱已被其他用户使用");
                }
            }
            existing.setEmail(email);
        }
        if (req.status() != null) {
            existing.setStatus(req.status());
            if (req.status() == 0) {
                userMapper.incrementTokenVersion(id);
            }
        }
        userMapper.updateProfile(existing);
        return toVO(userMapper.findById(id));
    }

    /** 启用/禁用用户：禁用时同步递增 token_version，强制旧 Token 失效 */
    @Transactional
    public UserVO updateStatus(Long id, Integer status) {
        SysUser existing = userMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        if ("admin".equalsIgnoreCase(existing.getUsername()) && status == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能禁用内置超级管理员账号");
        }
        userMapper.updateStatus(id, status);
        if (status == 0) {
            userMapper.incrementTokenVersion(id);
        }
        return toVO(userMapper.findById(id));
    }

    /** 为用户分配多角色（先删后插 sys_user_role 关联表） */
    @Transactional
    public UserVO assignRoles(Long id, AssignRolesRequest req) {
        SysUser existing = userMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        for (Long roleId : req.roleIds()) {
            if (roleMapper.findById(roleId) == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "角色 ID 不存在: " + roleId);
            }
        }
        userMapper.deleteUserRoles(id);
        for (Long roleId : req.roleIds()) {
            userMapper.insertUserRole(id, roleId);
        }
        return toVO(userMapper.findById(id));
    }

    @Transactional
    public void delete(Long id) {
        SysUser existing = userMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        if ("admin".equalsIgnoreCase(existing.getUsername())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能删除内置超级管理员账号");
        }
        userMapper.deleteById(id);
    }

    /** 数据库实体 SysUser -> 前端视图 UserVO（自动剥离 passwordHash 字段） */
    private UserVO toVO(SysUser u) {
        List<RoleSimpleVO> roles = roleMapper.findRolesByUserId(u.getId()).stream()
                .map(r -> new RoleSimpleVO(r.getId(), r.getRoleCode(), r.getRoleName()))
                .toList();
        return new UserVO(
                u.getId(), u.getUsername(), u.getNickname(), u.getEmail(),
                u.getStatus(), roles, u.getCreatedAt(), u.getUpdatedAt()
        );
    }
}
