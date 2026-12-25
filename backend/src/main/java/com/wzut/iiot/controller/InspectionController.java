package com.wzut.iiot.controller;

import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.common.Result;
import com.wzut.iiot.dto.BusinessDtos.InspectionCreateRequest;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.service.InspectionService;
import com.wzut.iiot.vo.ViewObjects.InspectionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "6. 设备点检记录管理")
@RestController
@RequestMapping("/api/inspections")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @Operation(summary = "服务端分页查询设备点检记录")
    @PreAuthorize("hasAuthority('inspection:list')")
    @GetMapping
    public Result<PageResult<InspectionVO>> list(@RequestParam(required = false) Long deviceId,
                                                 @RequestParam(required = false) String result,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return Result.ok(inspectionService.listPage(deviceId, result, page, size));
    }

    @Operation(summary = "录入设备点检记录")
    @PreAuthorize("hasAuthority('inspection:create')")
    @PostMapping
    public Result<InspectionVO> create(@Valid @RequestBody InspectionCreateRequest req,
                                       @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok("点检记录录入成功", inspectionService.create(req, loginUser));
    }

    @Operation(summary = "删除点检记录")
    @PreAuthorize("hasAuthority('inspection:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @AuthenticationPrincipal LoginUser loginUser) {
        inspectionService.delete(id, loginUser);
        return Result.okMessage("点检记录删除成功");
    }
}
