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

/**
 * 【答辩核心文件 4】认证业务层（注册 / 登录 / 退出登录 / 获取当前用户权限）
 *
 * 涉及的数据库表：
 * - sys_user（存账号、BCrypt密码哈希、启用状态、token_version）
 * - sys_role & sys_user_role（注册时给新用户绑定最低权限角色 OPERATOR）
 * - sys_role_permission & sys_permission（登录和 /me 时查询用户的全部接口权限）
 * - sys_token_blacklist（退出登录时拉黑当前 JWT 的 jti）
 */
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

    /**
     * 用户注册流程（带事务 @Transactional：写用户表和写用户-角色表要么同时成功，要么同时回滚）：
     * 1. 密码长度≥6且含字母数字已在 AuthDtos.RegisterRequest 通过 @Pattern 校验；
     * 2. 查 sys_user 表校验用户名和邮箱唯一性；
     * 3. 用 BCryptPasswordEncoder 把明文密码加盐哈希后再存入 sys_user.password_hash；
     * 4. 查 sys_role 找到 OPERATOR 角色，往关联表 sys_user_role 插入一条记录（默认最低权限）；
     * 5. 返回 UserProfileVO（不含密码字段）。
     */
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

        // 构造数据库实体并加密密码
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password())); // BCrypt 加盐哈希
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? username : req.nickname().trim());
        user.setEmail(email);
        user.setStatus(1);       // 默认启用
        user.setTokenVersion(1); // 初始令牌版本号为 1
        userMapper.insert(user); // INSERT INTO sys_user ... （执行后 user.id 会自动回填）

        // 新用户默认分配最低权限角色 OPERATOR -> 写入多对多关联表 sys_user_role
        SysRole defaultRole = roleMapper.findByCode("OPERATOR");
        if (defaultRole != null) {
            userMapper.insertUserRole(user.getId(), defaultRole.getId());
        }

        return buildUserProfile(user.getId());
    }

    /**
     * 用户登录流程：
     * 1. 按 username 查 sys_user 表；
     * 2. 用 BCrypt 比对明文密码与数据库哈希值；若用户不存在或密码不对，必须返回**完全相同的错误提示**，
     *    防止黑客通过报错信息枚举系统里有哪些合法用户名；
     * 3. 校验账号是否被管理员禁用（status != 1）；
     * 4. 签发带过期时间和 tokenVersion 的 JWT，并返回给前端。
     */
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
     * 退出登录流程（服务端真正使凭证失效的双保险机制）：
     * 1. 把当前 Token 的 jti 写入持久化黑名单表 sys_token_blacklist；
     * 2. 把数据库 sys_user 表的 token_version 字段执行 +1；
     * 效果：即使别人复制了旧 Token 用 Postman 直接调用任何接口，JwtAuthenticationFilter 都会拦截并返回 HTTP 401。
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

    /**
     * 查询当前登录用户的最新角色和权限列表（供前端 GET /api/auth/me 刷新使用）
     */
    public UserProfileVO currentUserProfile(LoginUser loginUser) {
        return buildUserProfile(loginUser.getUserId());
    }

    /**
     * 组装返回给前端的 UserProfileVO（刻意过滤掉 passwordHash 和 tokenVersion 等敏感字段）
     */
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
