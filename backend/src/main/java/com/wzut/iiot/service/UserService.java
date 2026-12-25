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
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? username : req.nickname().trim());
        user.setEmail(email);
        user.setStatus(1);
        user.setTokenVersion(1);
        userMapper.insert(user);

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
            // 禁用账号后立即使其现有 Token 失效
            userMapper.incrementTokenVersion(id);
        }
        return toVO(userMapper.findById(id));
    }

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
