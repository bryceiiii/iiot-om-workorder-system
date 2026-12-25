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

@Tag(name = "1. 认证与当前用户权限")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "用户注册（默认分配最低权限角色 OPERATOR）")
    @PostMapping("/register")
    public Result<UserProfileVO> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok("注册成功", authService.register(req));
    }

    @Operation(summary = "用户登录并签发 JWT")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok("登录成功", authService.login(req));
    }

    @Operation(summary = "退出登录（服务端黑名单 + 版本号失效，旧 Token 返回 401）")
    @PostMapping("/logout")
    public Result<Void> logout(@AuthenticationPrincipal LoginUser loginUser) {
        authService.logout(loginUser);
        return Result.okMessage("退出登录成功");
    }

    @Operation(summary = "获取当前登录用户的角色与接口权限列表")
    @GetMapping("/me")
    public Result<UserProfileVO> me(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(authService.currentUserProfile(loginUser));
    }
}
