package com.wzut.iiot.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 认证相关请求 DTO（带后端 Bean Validation 参数校验）
 */
public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(min = 3, max = 32, message = "用户名长度须在 3~32 个字符之间")
            String username,

            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 64, message = "密码长度不能少于 6 位")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,}$", message = "密码长度须≥6位且同时包含字母和数字")
            String password,

            @Size(max = 64, message = "昵称长度不能超过 64")
            String nickname,

            @Email(message = "邮箱格式不正确")
            String email
    ) {}

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空")
            String username,

            @NotBlank(message = "密码不能为空")
            String password
    ) {}
}
