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
 * JWT 认证与实时 RBAC 权限加载过滤器：
 * 1. 校验 Token 签名与过期时间；
 * 2. 校验服务端黑名单（sys_token_blacklist）与用户 token_version，退出后旧 Token 立即失效返回 401；
 * 3. 实时从数据库加载用户当前角色与接口权限，确保管理员修改角色权限后即时生效。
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
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtTokenProvider.parseClaims(token);
                String jti = claims.getId();
                Long userId = claims.get("uid", Number.class).longValue();
                Integer tokenVer = claims.get("ver", Number.class).intValue();

                // 1) 检查黑名单：已退出登录的 Token 直接视为无效
                if (jti != null && tokenBlacklistMapper.countByJti(jti) > 0) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                // 2) 检查用户存在性、启用状态与 tokenVersion
                SysUser user = userMapper.findById(userId);
                if (user == null || user.getStatus() == null || user.getStatus() != 1
                        || !tokenVer.equals(user.getTokenVersion())) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                // 3) 实时查库加载角色与接口级权限（管理员修改权限后即时生效）
                List<String> roleCodes = roleMapper.findRolesByUserId(userId).stream()
                        .map(SysRole::getRoleCode)
                        .toList();
                List<String> permCodes = permissionMapper.findPermCodesByUserId(userId);

                List<GrantedAuthority> authorities = new ArrayList<>();
                roleCodes.forEach(rc -> authorities.add(new SimpleGrantedAuthority("ROLE_" + rc)));
                permCodes.forEach(pc -> authorities.add(new SimpleGrantedAuthority(pc)));

                String expStr = claims.getExpiration() != null
                        ? claims.getExpiration().toInstant().toString()
                        : Instant.now().toString();

                LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), roleCodes, permCodes, jti, expStr);
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(loginUser, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
