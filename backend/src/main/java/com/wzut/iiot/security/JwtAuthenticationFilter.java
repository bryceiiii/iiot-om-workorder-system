package com.wzut.iiot.security;

import com.wzut.iiot.entity.SysRole;
import com.wzut.iiot.entity.SysUser;
import com.wzut.iiot.mapper.PermissionMapper;
import com.wzut.iiot.mapper.RoleMapper;
import com.wzut.iiot.mapper.TokenBlacklistMapper;
import com.wzut.iiot.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 【答辩核心文件 3】JWT 认证与 RBAC 实时权限加载过滤器（每次请求必经之地）
 *
 * 从数据库视角看，每次请求带着 Header "Authorization: Bearer <Token>" 进来时，本过滤器依次执行 4 次数据库校验：
 * 第 1 步：验签 & 验过期时间（内存密码学校验）；
 * 第 2 步：查 `sys_token_blacklist` 表，看当前 Token 的 jti 是否已被退出登录拉黑 -> 若拉黑，拒绝放行（最终返回 401）；
 * 第 3 步：查 `sys_user` 表，看用户是否存在、是否被禁用(status=0)、Token 里的 ver 是否等于数据库最新的 token_version -> 不一致则拒绝（返回 401）；
 * 第 4 步：联表查 `sys_user_role` + `sys_role` + `sys_role_permission` + `sys_permission`，把用户**此时此刻最新的权限**塞进 Spring Security 上下文。
 *
 * 【为什么管理员改完角色权限能“即时生效”？】
 * 就是因为第 4 步没有把权限写死在 Token 或代码里，而是每次请求都按数据库最新的 RBAC 关系实时加载！
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistMapper tokenBlacklistMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,
                                   TokenBlacklistMapper tokenBlacklistMapper,
                                   UserMapper userMapper,
                                   RoleMapper roleMapper,
                                   PermissionMapper permissionMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistMapper = tokenBlacklistMapper;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 取出请求头里的 Authorization: Bearer xxxxx
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                // 【第 1 步】解析并校验 JWT 签名和过期时间
                Claims claims = jwtTokenProvider.parseClaims(token);
                String jti = claims.getId();
                Long userId = claims.get("uid", Number.class).longValue();
                Integer tokenVer = claims.get("ver", Number.class).intValue();

                // 【第 2 步】查数据库黑名单表 sys_token_blacklist：
                // 如果用户已经点过退出登录，jti 就在黑名单里，直接清空登录态 -> 后续拦截返回 401
                if (jti != null && tokenBlacklistMapper.countByJti(jti) > 0) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                // 【第 3 步】查数据库 sys_user 表：
                // 校验用户存在、账号处于启用状态(status == 1)、且版本号与数据库一致（退出或被禁用时数据库版本号会 +1）
                SysUser user = userMapper.findById(userId);
                if (user == null || user.getStatus() == null || user.getStatus() != 1
                        || !tokenVer.equals(user.getTokenVersion())) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                // 【第 4 步】实时联表查库加载用户的最新角色和接口权限（RBAC 5 表联动）
                // 查 sys_role JOIN sys_user_role -> 得到如 ["OPERATOR"]
                List<String> roleCodes = roleMapper.findRolesByUserId(userId).stream()
                        .map(SysRole::getRoleCode)
                        .toList();
                // 查 sys_permission JOIN sys_role_permission JOIN sys_user_role -> 得到如 ["device:list", "order:create", ...]
                List<String> permCodes = permissionMapper.findPermCodesByUserId(userId);

                // 把角色和接口级权限包装成 Spring Security 认识的 GrantedAuthority 列表，
                // 供后面 Controller 上的 @PreAuthorize("hasAuthority('device:create')") 进行比对
                List<GrantedAuthority> authorities = new ArrayList<>();
                roleCodes.forEach(rc -> authorities.add(new SimpleGrantedAuthority("ROLE_" + rc)));
                permCodes.forEach(pc -> authorities.add(new SimpleGrantedAuthority(pc)));

                String expStr = claims.getExpiration() != null
                        ? claims.getExpiration().toInstant().toString()
                        : Instant.now().toString();

                // 把当前登录人信息存入当前线程的 SecurityContext，后续 Controller 可用 @AuthenticationPrincipal LoginUser 直接拿到
                LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), roleCodes, permCodes, jti, expStr);
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(loginUser, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtException | IllegalArgumentException ex) {
                // Token 伪造、格式错误或已过期 -> 清空上下文，后续将返回 401
                SecurityContextHolder.clearContext();
            }
        }
        // 继续往后交给 Spring Security 和 Controller 处理
        filterChain.doFilter(request, response);
    }
}
