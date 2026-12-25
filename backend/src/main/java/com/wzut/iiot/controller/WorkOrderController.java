package com.wzut.iiot.controller;

import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.common.Result;
import com.wzut.iiot.dto.BusinessDtos.WorkOrderActionRequest;
import com.wzut.iiot.dto.BusinessDtos.WorkOrderCreateRequest;
import com.wzut.iiot.dto.BusinessDtos.WorkOrderUpdateRequest;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.service.WorkOrderService;
import com.wzut.iiot.vo.ViewObjects.WorkOrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "5. 工业运维工单与跨角色状态流转")
@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @Operation(summary = "服务端分页查询工单（支持关键词/状态/设备筛选）")
    @PreAuthorize("hasAuthority('order:list')")
    @GetMapping
    public Result<PageResult<WorkOrderVO>> list(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(required = false) Long deviceId,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return Result.ok(workOrderService.listPage(keyword, status, deviceId, page, size));
    }

    @Operation(summary = "查询工单详情")
    @PreAuthorize("hasAuthority('order:list')")
    @GetMapping("/{id}")
    public Result<WorkOrderVO> detail(@PathVariable Long id) {
        return Result.ok(workOrderService.getById(id));
    }

    @Operation(summary = "提交故障报修工单（初始状态 PENDING）")
    @PreAuthorize("hasAuthority('order:create')")
    @PostMapping
    public Result<WorkOrderVO> create(@Valid @RequestBody WorkOrderCreateRequest req,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok("报修工单提交成功", workOrderService.create(req, loginUser));
    }

    @Operation(summary = "修改工单（普通用户仅可修改本人待接单工单，防水平越权）")
    @PreAuthorize("hasAuthority('order:update')")
    @PutMapping("/{id}")
    public Result<WorkOrderVO> update(@PathVariable Long id,
                                      @Valid @RequestBody WorkOrderUpdateRequest req,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok("工单更新成功", workOrderService.update(id, req, loginUser));
    }

    @Operation(summary = "删除工单（普通用户仅可删除本人待接单工单，防水平越权）")
    @PreAuthorize("hasAuthority('order:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @AuthenticationPrincipal LoginUser loginUser) {
        workOrderService.delete(id, loginUser);
        return Result.okMessage("工单删除成功");
    }

    @Operation(summary = "运维工程师接单（PENDING -> IN_PROGRESS）")
    @PreAuthorize("hasAuthority('order:accept')")
    @PatchMapping("/{id}/accept")
    public Result<WorkOrderVO> accept(@PathVariable Long id,
                                      @Valid @RequestBody(required = false) WorkOrderActionRequest req,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok("接单成功，已进入维修处理中", workOrderService.accept(id, req, loginUser));
    }

    @Operation(summary = "运维工程师完工验收（IN_PROGRESS -> COMPLETED）")
    @PreAuthorize("hasAuthority('order:complete')")
    @PatchMapping("/{id}/complete")
    public Result<WorkOrderVO> complete(@PathVariable Long id,
                                        @Valid @RequestBody(required = false) WorkOrderActionRequest req,
                                        @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok("工单已完工验收，关联设备已恢复运行", workOrderService.complete(id, req, loginUser));
    }

    @Operation(summary = "运维工程师驳回工单（PENDING/IN_PROGRESS -> REJECTED）")
    @PreAuthorize("hasAuthority('order:reject')")
    @PatchMapping("/{id}/reject")
    public Result<WorkOrderVO> reject(@PathVariable Long id,
                                      @Valid @RequestBody(required = false) WorkOrderActionRequest req,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok("工单已驳回", workOrderService.reject(id, req, loginUser));
    }
}
