package com.wzut.iiot.controller;

import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.common.Result;
import com.wzut.iiot.dto.BusinessDtos.DeviceSaveRequest;
import com.wzut.iiot.service.DeviceService;
import com.wzut.iiot.vo.ViewObjects.DeviceVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "4. 工业设备台账管理")
@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @Operation(summary = "服务端分页查询工业设备（支持关键词与运行状态筛选）")
    @PreAuthorize("hasAuthority('device:list')")
    @GetMapping
    public Result<PageResult<DeviceVO>> list(@RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return Result.ok(deviceService.listPage(keyword, status, page, size));
    }

    @Operation(summary = "查询设备详情")
    @PreAuthorize("hasAuthority('device:list')")
    @GetMapping("/{id}")
    public Result<DeviceVO> detail(@PathVariable Long id) {
        return Result.ok(deviceService.getById(id));
    }

    @Operation(summary = "新增工业设备")
    @PreAuthorize("hasAuthority('device:create')")
    @PostMapping
    public Result<DeviceVO> create(@Valid @RequestBody DeviceSaveRequest req) {
        return Result.ok("设备新增成功", deviceService.create(req));
    }

    @Operation(summary = "编辑工业设备")
    @PreAuthorize("hasAuthority('device:update')")
    @PutMapping("/{id}")
    public Result<DeviceVO> update(@PathVariable Long id, @Valid @RequestBody DeviceSaveRequest req) {
        return Result.ok("设备更新成功", deviceService.update(id, req));
    }

    @Operation(summary = "删除工业设备")
    @PreAuthorize("hasAuthority('device:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.okMessage("设备删除成功");
    }
}
