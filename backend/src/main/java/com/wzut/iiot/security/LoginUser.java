package com.wzut.iiot.security;

import java.util.List;

/**
 * 当前已认证用户上下文对象（存放于 Spring SecurityContext 中）
 */
public class LoginUser {
    private final Long userId;
    private final String username;
    private final List<String> roles;
    private final List<String> permissions;
    private final String jti;
    private final String tokenExpiredAt;

    public LoginUser(Long userId, String username, List<String> roles, List<String> permissions,
                     String jti, String tokenExpiredAt) {
        this.userId = userId;
        this.username = username;
        this.roles = roles;
        this.permissions = permissions;
        this.jti = jti;
        this.tokenExpiredAt = tokenExpiredAt;
    }

    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public List<String> getRoles() { return roles; }
    public List<String> getPermissions() { return permissions; }
    public String getJti() { return jti; }
    public String getTokenExpiredAt() { return tokenExpiredAt; }

    public boolean isAdmin() {
        return roles != null && roles.contains("ADMIN");
    }
}
