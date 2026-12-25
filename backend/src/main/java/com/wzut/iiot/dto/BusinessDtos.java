package com.wzut.iiot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 工业设备、运维工单与点检记录请求 DTO
 */
public final class BusinessDtos {

    private BusinessDtos() {}

    public record DeviceSaveRequest(
            @NotBlank(message = "设备编号不能为空")
            @Size(max = 50, message = "设备编号长度不能超过 50")
            String deviceCode,

            @NotBlank(message = "设备名称不能为空")
            @Size(max = 100, message = "设备名称长度不能超过 100")
            String deviceName,

            @Size(max = 64, message = "设备型号长度不能超过 64")
            String model,

            @NotBlank(message = "所属车间不能为空")
            @Size(max = 64, message = "车间名称长度不能超过 64")
            String workshop,

            @Pattern(regexp = "^(RUNNING|FAULT|MAINTENANCE|OFFLINE)$", message = "设备状态须为 RUNNING/FAULT/MAINTENANCE/OFFLINE")
            String status
    ) {}

    public record WorkOrderCreateRequest(
            @NotNull(message = "关联设备 ID 不能为空")
            Long deviceId,

            @NotBlank(message = "报修标题不能为空")
            @Size(max = 128, message = "报修标题长度不能超过 128")
            String title,

            @NotBlank(message = "故障描述不能为空")
            String faultDesc,

            @Pattern(regexp = "^(LOW|MEDIUM|HIGH|URGENT)$", message = "优先级须为 LOW/MEDIUM/HIGH/URGENT")
            String priority
    ) {}

    public record WorkOrderUpdateRequest(
            @NotBlank(message = "报修标题不能为空")
            @Size(max = 128, message = "报修标题长度不能超过 128")
            String title,

            @NotBlank(message = "故障描述不能为空")
            String faultDesc,

            @Pattern(regexp = "^(LOW|MEDIUM|HIGH|URGENT)$", message = "优先级须为 LOW/MEDIUM/HIGH/URGENT")
            String priority
    ) {}

    public record WorkOrderActionRequest(
            @Size(max = 500, message = "处理说明不能超过 500 字")
            String handleRemark
    ) {}

    public record InspectionCreateRequest(
            @NotNull(message = "设备 ID 不能为空")
            Long deviceId,

            @Pattern(regexp = "^(NORMAL|ABNORMAL)$", message = "点检结果须为 NORMAL 或 ABNORMAL")
            String result,

            Double temperature,

            @NotBlank(message = "点检详情不能为空")
            String detail
    ) {}
}
