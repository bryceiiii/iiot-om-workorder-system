package com.wzut.iiot.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wzut.iiot.common.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 【答辩核心文件 1】Spring Security 6 全局安全配置类
 *
 * 通俗理解：这是整个后端的“安检总大门”，所有 HTTP 请求进来之前都要先过这里。
 *
 * 【对应课程考核点】：
 * 1. @EnableMethodSecurity：开启方法级权限注解 @PreAuthorize，让每个 Controller 接口在后端强制验权；
 * 2. PasswordEncoder(BCrypt)：规定全系统密码统一用 BCrypt 加盐哈希加密存入 sys_user.password_hash，禁止明文/MD5；
 * 3. STATELESS 无状态策略：不使用服务器 Session，完全靠请求头里的 JWT Token 识别身份；
 * 4. 统一 JSON 返回 401（未登录/Token失效）和 403（已登录但无权限），方便前端和 Postman 直观展示。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // 关键：没有这个注解，Controller 上的 @PreAuthorize("hasAuthority('...')") 就不会生效！
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, ObjectMapper objectMapper) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
    }

    /**
     * 密码加密器：BCrypt 每次加密会自动生成随机盐值（Salt），
     * 所以同样的明文密码（如 Admin123）每次加密生成的 60 位哈希串都不同，安全性极高。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 配置 HTTP 安全过滤链（规定哪些接口公开、哪些必须登录、出错返回什么）
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 前后端分离使用 JWT，不需要传统表单的 CSRF 令牌
                .csrf(AbstractHttpConfigurer::disable)
                // 允许 Vue 3 前端（如 localhost:5173）跨域调用后端（localhost:8080）
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // 无状态会话：服务器不保存 HttpSession，每次请求凭 JWT 认证
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 配置 URL 放行白名单
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/register", // 注册接口允许匿名访问
                                "/api/auth/login",    // 登录接口允许匿名访问
                                "/swagger-ui.html",   // Swagger 在线接口文档页面放行
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        // 除白名单外，所有 /api/** 接口必须携带有效 JWT 登录凭证
                        .anyRequest().authenticated()
                )
                // 自定义未认证(401)与无权限(403)的 JSON 响应格式，不返回默认 HTML 错误页
                .exceptionHandling(ex -> ex
                        // 情况 A：没带 Token、Token 过期、或退出登录后继续用旧 Token -> 返回 HTTP 401
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(objectMapper.writeValueAsString(
                                    Result.fail(401, "未登录或 Token 已失效，请重新登录")));
                        })
                        // 情况 B：已登录，但该用户角色没有对应接口的权限（@PreAuthorize 拦截）-> 返回 HTTP 403
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(objectMapper.writeValueAsString(
                                    Result.fail(403, "权限不足，禁止访问该接口")));
                        })
                )
                // 把我们自己写的 JWT 验签 & 实时查库加载权限过滤器，插在 Spring Security 默认登录过滤器之前执行
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * 跨域（CORS）配置：允许前端发送 GET/POST/PUT/PATCH/DELETE 等 RESTful 请求
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
