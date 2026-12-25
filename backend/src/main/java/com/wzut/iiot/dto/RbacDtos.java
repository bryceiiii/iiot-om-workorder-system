package com.wzut.iiot.dto;

import jakarta.validation.constraints.*;
import java.util.List;

/**
 * RBAC 用户与角色管理请求 DTO
 */
public final class RbacDtos {

    private RbacDtos() {}

    public record UserCreateRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(min = 3, max = 32, message = "用户名长度须在 3~32 之间")
            String username,

            @NotBlank(message = "密码不能为空")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,}$", message = "密码长度须≥6位且同时包含字母和数字")
            String password,

            String nickname,

            @Email(message = "邮箱格式不正确")
            String email,

            List<Long> roleIds
    ) {}

    public record UserUpdateRequest(
            @Size(max = 64, message = "昵称过长")
            String nickname,

            @Email(message = "邮箱格式不正确")
            String email,

            @Min(value = 0, message = "状态值只能为 0 或 1")
            @Max(value = 1, message = "状态值只能为 0 或 1")
            Integer status
    ) {}

    public record UserStatusRequest(
            @NotNull(message = "状态不能为空")
            @Min(0) @Max(1)
            Integer status
    ) {}

    public record AssignRolesRequest(
            @NotEmpty(message = "至少分配一个角色")
            List<Long> roleIds
    ) {}

    public record RoleSaveRequest(
            @NotBlank(message = "角色编码不能为空")
            @Size(max = 50, message = "角色编码长度不能超过 50")
            String roleCode,

            @NotBlank(message = "角色名称不能为空")
            @Size(max = 64, message = "角色名称长度不能超过 64")
            String roleName,

            @Size(max = 255, message = "描述过长")
            String description
    ) {}

    public record AssignPermissionsRequest(
            @NotNull(message = "权限列表不能为 null")
            List<Long> permissionIds
    ) {}
}
