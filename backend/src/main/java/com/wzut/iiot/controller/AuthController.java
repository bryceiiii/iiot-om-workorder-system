package com.wzut.iiot.controller;

import com.wzut.iiot.common.Result;
import com.wzut.iiot.dto.AuthDtos.LoginRequest;
import com.wzut.iiot.dto.AuthDtos.RegisterRequest;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.service.AuthService;
import com.wzut.iiot.vo.ViewObjects.LoginVO;
import com.wzut.iiot.vo.ViewObjects.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口层（严格遵循 MVC 分层规范）：
 * - Controller 只负责接收 HTTP 参数、触发 @Valid 校验、调用 AuthService 并返回统一 Result<VO>；
 * - 具体的查库、BCrypt 密码比对、JWT 签发和黑名单写入全部封装在 AuthService 中。
 */
@Tag(name = "1. 认证与当前用户权限")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 注册接口：@Valid 会自动触发 RegisterRequest 中的密码复杂度正则校验（≥6位且含字母数字） */
    @Operation(summary = "用户注册（默认分配最低权限角色 OPERATOR）")
    @PostMapping("/register")
    public Result<UserProfileVO> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok("注册成功", authService.register(req));
    }

    /** 登录接口：校验通过后返回 JWT Token 和用户 VO（绝不返回数据库密码字段） */
    @Operation(summary = "用户登录并签发 JWT")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok("登录成功", authService.login(req));
    }

    /**
     * 退出登录接口：@AuthenticationPrincipal LoginUser 会直接从 Spring SecurityContext 中取出当前登录人，
     * 交给 AuthService 写入黑名单表 + 递增 token_version，保证旧 Token 再调任何接口都返回 401
     */
    @Operation(summary = "退出登录（服务端黑名单 + 版本号失效，旧 Token 返回 401）")
    @PostMapping("/logout")
    public Result<Void> logout(@AuthenticationPrincipal LoginUser loginUser) {
        authService.logout(loginUser);
        return Result.okMessage("退出登录成功");
    }

    /** 获取当前登录用户的最新角色列表与权限列表（供前端刷新菜单/权限展示） */
    @Operation(summary = "获取当前登录用户的角色与接口权限列表")
    @GetMapping("/me")
    public Result<UserProfileVO> me(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(authService.currentUserProfile(loginUser));
    }
}
