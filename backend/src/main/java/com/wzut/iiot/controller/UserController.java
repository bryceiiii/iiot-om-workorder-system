package com.wzut.iiot.controller;

import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.common.Result;
import com.wzut.iiot.dto.RbacDtos.AssignRolesRequest;
import com.wzut.iiot.dto.RbacDtos.UserCreateRequest;
import com.wzut.iiot.dto.RbacDtos.UserStatusRequest;
import com.wzut.iiot.dto.RbacDtos.UserUpdateRequest;
import com.wzut.iiot.service.UserService;
import com.wzut.iiot.vo.ViewObjects.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "2. RBAC 用户管理")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "分页查询用户列表")
    @PreAuthorize("hasAuthority('user:list')")
    @GetMapping
    public Result<PageResult<UserVO>> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return Result.ok(userService.listPage(keyword, status, page, size));
    }

    @Operation(summary = "查询用户详情")
    @PreAuthorize("hasAuthority('user:list')")
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.ok(userService.getById(id));
    }

    @Operation(summary = "新增用户")
    @PreAuthorize("hasAuthority('user:manage')")
    @PostMapping
    public Result<UserVO> create(@Valid @RequestBody UserCreateRequest req) {
        return Result.ok("用户创建成功", userService.create(req));
    }

    @Operation(summary = "编辑用户信息")
    @PreAuthorize("hasAuthority('user:manage')")
    @PutMapping("/{id}")
    public Result<UserVO> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest req) {
        return Result.ok("用户更新成功", userService.update(id, req));
    }

    @Operation(summary = "启用或禁用用户账号")
    @PreAuthorize("hasAuthority('user:manage')")
    @PatchMapping("/{id}/status")
    public Result<UserVO> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest req) {
        return Result.ok("状态更新成功", userService.updateStatus(id, req.status()));
    }

    @Operation(summary = "为用户分配角色（支持多角色）")
    @PreAuthorize("hasAuthority('user:manage')")
    @PutMapping("/{id}/roles")
    public Result<UserVO> assignRoles(@PathVariable Long id, @Valid @RequestBody AssignRolesRequest req) {
        return Result.ok("角色分配成功", userService.assignRoles(id, req));
    }

    @Operation(summary = "删除用户")
    @PreAuthorize("hasAuthority('user:manage')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.okMessage("用户删除成功");
    }
}
