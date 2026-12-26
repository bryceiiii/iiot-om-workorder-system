package com.wzut.iiot.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * 【答辩核心文件 2】JWT 令牌生成与解析工具类
 *
 * 通俗理解：就像给登录成功的用户发一张“防伪电子门禁卡”（Token）。
 * 这张卡里只存了 4 个关键字段（绝对不存密码，也不把权限写死在卡里）：
 * - jti：这张卡的全球唯一编号（UUID），退出登录时会把 jti 记入数据库黑名单表 sys_token_blacklist；
 * - uid：对应数据库 sys_user 表的主键 id；
 * - ver：对应数据库 sys_user.token_version 字段，退出登录或禁用用户时数据库里 ver 会 +1，导致旧卡立刻作废；
 * - exp：过期时间（默认 2 小时），过期后自动失效。
 */
@Component
public class JwtTokenProvider {

    /** 服务端私密签名密钥（从 application.yml 的 app.jwt.secret 读取），防前端伪造篡改 */
    private final SecretKey secretKey;

    /** Token 有效时长（毫秒），默认 7200000ms = 2 小时 */
    private final long expirationMs;

    public JwtTokenProvider(@Value("${app.jwt.secret}") String secret,
                            @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /**
     * 登录成功时调用：根据用户主键 ID、用户名和数据库当前的 tokenVersion 签发一张 JWT
     */
    public String generateToken(Long userId, String username, Integer tokenVersion) {
        Instant now = Instant.now();
        Instant exp = now.plusMillis(expirationMs);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())                  // 生成唯一 jti，用于退出登录黑名单拉黑
                .subject(username)                                 // 主题：用户名
                .claim("uid", userId)                              // 自定义载荷：sys_user.id
                .claim("ver", tokenVersion == null ? 1 : tokenVersion) // 自定义载荷：sys_user.token_version
                .issuedAt(Date.from(now))                          // 签发时间
                .expiration(Date.from(exp))                        // 过期时间（考核要求：必须有过期时间）
                .signWith(secretKey)                               // HMAC-SHA256 签名防篡改
                .compact();
    }

    /**
     * 每次请求到来时调用：验证签名是否合法、是否过期，合法则解析出里面的 jti/uid/ver
     * 若 Token 被篡改或已过期，JJWT 会直接抛出 JwtException
     */
    public Claims parseClaims(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }
}
