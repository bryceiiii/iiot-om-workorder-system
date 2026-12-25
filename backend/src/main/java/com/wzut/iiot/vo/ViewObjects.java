package com.wzut.iiot.vo;

import java.util.List;

/**
 * 前端视图对象 VO（严禁返回密码等敏感字段）
 */
public final class ViewObjects {

    private ViewObjects() {}

    public record LoginVO(
            String token,
            String tokenType,
            long expiresInSeconds,
            UserProfileVO user
    ) {}

    public record UserProfileVO(
            Long id,
            String username,
            String nickname,
            String email,
            Integer status,
            List<String> roles,
            List<String> permissions
    ) {}

    public record UserVO(
            Long id,
            String username,
            String nickname,
            String email,
            Integer status,
            List<RoleSimpleVO> roles,
            String createdAt,
            String updatedAt
    ) {}

    public record RoleSimpleVO(
            Long id,
            String roleCode,
            String roleName
    ) {}

    public record RoleVO(
            Long id,
            String roleCode,
            String roleName,
            String description,
            List<PermissionVO> permissions,
            String createdAt,
            String updatedAt
    ) {}

    public record PermissionVO(
            Long id,
            String permCode,
            String permName,
            String module,
            String apiPattern
    ) {}

    public record DeviceVO(
            Long id,
            String deviceCode,
            String deviceName,
            String model,
            String workshop,
            String status,
            String createdAt,
            String updatedAt
    ) {}

    public record WorkOrderVO(
            Long id,
            String orderNo,
            Long deviceId,
            String deviceCode,
            String deviceName,
            String title,
            String faultDesc,
            String priority,
            String status,
            Long creatorId,
            String creatorName,
            Long assigneeId,
            String assigneeName,
            String handleRemark,
            String createdAt,
            String updatedAt
    ) {}

    public record InspectionVO(
            Long id,
            Long deviceId,
            String deviceCode,
            String deviceName,
            Long inspectorId,
            String inspectorName,
            String result,
            Double temperature,
            String detail,
            String createdAt,
            String updatedAt
    ) {}
}
