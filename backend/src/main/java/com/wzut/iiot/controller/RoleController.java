package com.wzut.iiot.controller;

import com.wzut.iiot.common.Result;
import com.wzut.iiot.dto.RbacDtos.AssignPermissionsRequest;
import com.wzut.iiot.dto.RbacDtos.RoleSaveRequest;
import com.wzut.iiot.service.RoleService;
import com.wzut.iiot.vo.ViewObjects.PermissionVO;
import com.wzut.iiot.vo.ViewObjects.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "3. RBAC 角色与权限管理")
@RestController
@RequestMapping("/api")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @Operation(summary = "查询所有角色及其权限列表")
    @PreAuthorize("hasAuthority('role:list')")
    @GetMapping("/roles")
    public Result<List<RoleVO>> listRoles() {
        return Result.ok(roleService.listAllRoles());
    }

    @Operation(summary = "查询所有可分配的接口级权限")
    @PreAuthorize("hasAuthority('role:list')")
    @GetMapping("/permissions")
    public Result<List<PermissionVO>> listPermissions() {
        return Result.ok(roleService.listAllPermissions());
    }

    @Operation(summary = "新增角色")
    @PreAuthorize("hasAuthority('role:manage')")
    @PostMapping("/roles")
    public Result<RoleVO> createRole(@Valid @RequestBody RoleSaveRequest req) {
        return Result.ok("角色创建成功", roleService.createRole(req));
    }

    @Operation(summary = "编辑角色")
    @PreAuthorize("hasAuthority('role:manage')")
    @PutMapping("/roles/{id}")
    public Result<RoleVO> updateRole(@PathVariable Long id, @Valid @RequestBody RoleSaveRequest req) {
        return Result.ok("角色更新成功", roleService.updateRole(id, req));
    }

    @Operation(summary = "删除角色")
    @PreAuthorize("hasAuthority('role:manage')")
    @DeleteMapping("/roles/{id}")
    public Result<Void> deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
        return Result.okMessage("角色删除成功");
    }

    @Operation(summary = "为角色动态分配接口级权限（保存后即时生效）")
    @PreAuthorize("hasAuthority('role:manage')")
    @PutMapping("/roles/{id}/permissions")
    public Result<RoleVO> assignPermissions(@PathVariable Long id,
                                            @Valid @RequestBody AssignPermissionsRequest req) {
        return Result.ok("权限配置已更新并即时生效", roleService.assignPermissions(id, req));
    }
}
