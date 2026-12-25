package com.wzut.iiot.service;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.dto.AuthDtos.LoginRequest;
import com.wzut.iiot.dto.AuthDtos.RegisterRequest;
import com.wzut.iiot.entity.SysRole;
import com.wzut.iiot.entity.SysUser;
import com.wzut.iiot.mapper.PermissionMapper;
import com.wzut.iiot.mapper.RoleMapper;
import com.wzut.iiot.mapper.TokenBlacklistMapper;
import com.wzut.iiot.mapper.UserMapper;
import com.wzut.iiot.security.JwtTokenProvider;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.vo.ViewObjects.LoginVO;
import com.wzut.iiot.vo.ViewObjects.UserProfileVO;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final TokenBlacklistMapper tokenBlacklistMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserMapper userMapper,
                       RoleMapper roleMapper,
                       PermissionMapper permissionMapper,
                       TokenBlacklistMapper tokenBlacklistMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.tokenBlacklistMapper = tokenBlacklistMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public UserProfileVO register(RegisterRequest req) {
        String username = req.username().trim();
        if (userMapper.findByUsername(username) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在，请更换其他用户名");
        }
        String email = (req.email() == null || req.email().isBlank()) ? null : req.email().trim();
        if (email != null && userMapper.findByEmail(email) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "该邮箱已被注册");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? username : req.nickname().trim());
        user.setEmail(email);
        user.setStatus(1);
        user.setTokenVersion(1);
        userMapper.insert(user);

        // 新用户默认分配最低权限角色 OPERATOR
        SysRole defaultRole = roleMapper.findByCode("OPERATOR");
        if (defaultRole != null) {
            userMapper.insertUserRole(user.getId(), defaultRole.getId());
        }

        return buildUserProfile(user.getId());
    }

    public LoginVO login(LoginRequest req) {
        SysUser user = userMapper.findByUsername(req.username().trim());
        // 统一错误提示，不泄露「用户不存在」还是「密码错误」
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "当前账号已被禁用，请联系管理员");
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getTokenVersion());
        UserProfileVO profile = buildUserProfile(user.getId());
        return new LoginVO(token, "Bearer", jwtTokenProvider.getExpirationSeconds(), profile);
    }

    /**
     * 退出登录：同时写入服务端黑名单并递增用户 token_version，确保旧 Token 调用任何接口均返回 401
     */
    @Transactional
    public void logout(LoginUser loginUser) {
        if (loginUser == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "未登录");
        }
        if (loginUser.getJti() != null) {
            tokenBlacklistMapper.insert(loginUser.getJti(), loginUser.getUserId(), loginUser.getTokenExpiredAt());
        }
        userMapper.incrementTokenVersion(loginUser.getUserId());
    }

    public UserProfileVO currentUserProfile(LoginUser loginUser) {
        return buildUserProfile(loginUser.getUserId());
    }

    private UserProfileVO buildUserProfile(Long userId) {
        SysUser user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        List<String> roles = roleMapper.findRolesByUserId(userId).stream()
                .map(SysRole::getRoleCode)
                .toList();
        List<String> permissions = permissionMapper.findPermCodesByUserId(userId);
        return new UserProfileVO(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getEmail(),
                user.getStatus(),
                roles,
                permissions
        );
    }
}
