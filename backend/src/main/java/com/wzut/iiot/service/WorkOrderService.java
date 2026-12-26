package com.wzut.iiot.service;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.dto.BusinessDtos.WorkOrderActionRequest;
import com.wzut.iiot.dto.BusinessDtos.WorkOrderCreateRequest;
import com.wzut.iiot.dto.BusinessDtos.WorkOrderUpdateRequest;
import com.wzut.iiot.entity.BizWorkOrder;
import com.wzut.iiot.mapper.DeviceMapper;
import com.wzut.iiot.mapper.WorkOrderMapper;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.vo.ViewObjects.WorkOrderVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 【答辩核心文件 5】运维工单核心业务层（跨角色状态机 + 防水平越权数据归属校验）
 *
 * 从数据库视角理解本类操作的表与关系：
 * - 主表 `biz_work_order`（运维工单表），通过外键 `device_id` 关联 `biz_device`（1台设备对应N张工单，1:N 关系）；
 * - 通过外键 `creator_id` 记录“是谁提交的报修单”（用于防水平越权比对）；
 * - 通过外键 `assignee_id` 记录“是哪位运维工程师接单处理的”。
 *
 * 【对应课程核心考核点】：
 * 1. 跨角色状态流转：操作员提交(PENDING) -> 工程师接单(IN_PROGRESS) -> 工程师完工(COMPLETED) / 驳回(REJECTED)；
 * 2. 拦截非法状态跳转：比如 PENDING 直接调完工接口，或对已完工/已驳回的终态工单再次操作 -> 抛出 400 拒绝；
 * 3. 防水平越权（checkOwnership）：普通用户只能改/删自己 creator_id 对应的待接单工单，篡改 URL 里的 ID 操作他人数据 -> 抛出 403 拒绝；
 * 4. 事务联动（@Transactional）：接单时同步把关联设备改为 FAULT，完工时同步恢复 RUNNING，保证两张表数据一致。
 */
@Service
public class WorkOrderService {

    /** 工单 4 种合法状态常量（对应数据库 biz_work_order.status 字段） */
    public static final String STATUS_PENDING = "PENDING";         // 待接单（操作员刚提交）
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS"; // 维修处理中（工程师已接单）
    public static final String STATUS_COMPLETED = "COMPLETED";     // 已完工验收（终态）
    public static final String STATUS_REJECTED = "REJECTED";       // 已驳回（终态）

    private final WorkOrderMapper workOrderMapper;
    private final DeviceMapper deviceMapper;

    public WorkOrderService(WorkOrderMapper workOrderMapper, DeviceMapper deviceMapper) {
        this.workOrderMapper = workOrderMapper;
        this.deviceMapper = deviceMapper;
    }

    /**
     * 服务端分页与多条件筛选查询（SQL 层使用 LIMIT 和 OFFSET 实现真正的数据库物理分页）
     */
    public PageResult<WorkOrderVO> listPage(String keyword, String status, Long deviceId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<WorkOrderVO> records = workOrderMapper.findVoPage(keyword, status, deviceId, safeSize, offset);
        long total = workOrderMapper.countPage(keyword, status, deviceId);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public WorkOrderVO getById(Long id) {
        WorkOrderVO vo = workOrderMapper.findVoById(id);
        if (vo == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "运维工单不存在");
        }
        return vo;
    }

    /**
     * 【状态流转第 1 步】操作员/工程师提交故障报修工单 -> 初始状态强制写死为 PENDING
     */
    @Transactional
    public WorkOrderVO create(WorkOrderCreateRequest req, LoginUser loginUser) {
        // 先校验外键 device_id 在 biz_device 表中真实存在，避免插入脏外键
        if (deviceMapper.findById(req.deviceId()) == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "关联的工业设备不存在");
        }
        // 生成唯一工单号（对应 biz_work_order.order_no 唯一约束）
        String orderNo = "WO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999);

        BizWorkOrder order = new BizWorkOrder();
        order.setOrderNo(orderNo);
        order.setDeviceId(req.deviceId());
        order.setTitle(req.title().trim());
        order.setFaultDesc(req.faultDesc().trim());
        order.setPriority(req.priority() == null ? "MEDIUM" : req.priority());
        order.setStatus(STATUS_PENDING);             // 初始状态必为 PENDING
        order.setCreatorId(loginUser.getUserId());   // 关键：从当前登录上下文取 userId 写入 creator_id，不信任前端传参
        order.setHandleRemark("");
        workOrderMapper.insert(order);
        return workOrderMapper.findVoById(order.getId());
    }

    /**
     * 修改工单内容：
     * 1. 先执行 checkOwnership() 防水平越权（不是自己创建的单直接返回 403）；
     * 2. 再检查状态：只有还没接单(PENDING)的工单才允许改内容，已接单或终态禁止修改。
     */
    @Transactional
    public WorkOrderVO update(Long id, WorkOrderUpdateRequest req, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        checkOwnership(existing, loginUser); // 防水平越权核心校验
        if (!STATUS_PENDING.equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "当前工单状态为 " + existing.getStatus() + "，仅待接单(PENDING)状态的工单允许修改内容");
        }
        existing.setTitle(req.title().trim());
        existing.setFaultDesc(req.faultDesc().trim());
        existing.setPriority(req.priority() == null ? existing.getPriority() : req.priority());
        workOrderMapper.updateContent(existing);
        return workOrderMapper.findVoById(id);
    }

    /**
     * 删除工单：同样先执行防水平越权校验，且普通用户不能删除已进入处理或终态的工单
     */
    @Transactional
    public void delete(Long id, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        checkOwnership(existing, loginUser); // 防水平越权核心校验
        if (!loginUser.isAdmin() && !STATUS_PENDING.equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "工单已进入处理或终态，普通用户不可删除");
        }
        workOrderMapper.deleteById(id);
    }

    /**
     * 【状态流转第 2 步】运维工程师接单：
     * 严格状态校验：仅允许 PENDING -> IN_PROGRESS，其他状态调用直接返回 400 拒绝！
     * 数据库联动：同时把 biz_work_order.assignee_id 设为当前工程师，并把 biz_device.status 改为 FAULT。
     */
    @Transactional
    public WorkOrderVO accept(Long id, WorkOrderActionRequest req, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        if (!STATUS_PENDING.equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "非法状态跳转：仅 PENDING 状态允许接单，当前状态为 " + existing.getStatus());
        }
        String remark = (req != null && req.handleRemark() != null) ? req.handleRemark().trim() : "已接单处理";
        workOrderMapper.updateWorkflow(id, STATUS_IN_PROGRESS, loginUser.getUserId(), remark);
        deviceMapper.updateStatus(existing.getDeviceId(), "FAULT"); // 联动更新设备状态表
        return workOrderMapper.findVoById(id);
    }

    /**
     * 【状态流转第 3 步】运维工程师完工验收：
     * 严格状态校验：仅允许 IN_PROGRESS -> COMPLETED（跳过接单直接完工会被拦截返回 400）！
     * 数据库联动：修好后把 biz_device.status 恢复为 RUNNING。
     */
    @Transactional
    public WorkOrderVO complete(Long id, WorkOrderActionRequest req, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        if (!STATUS_IN_PROGRESS.equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "非法状态跳转：仅 IN_PROGRESS 状态允许完工验收，当前状态为 " + existing.getStatus());
        }
        String remark = (req != null && req.handleRemark() != null && !req.handleRemark().isBlank())
                ? req.handleRemark().trim() : "维修完成并验收通过";
        workOrderMapper.updateWorkflow(id, STATUS_COMPLETED, loginUser.getUserId(), remark);
        deviceMapper.updateStatus(existing.getDeviceId(), "RUNNING"); // 联动恢复设备正常状态
        return workOrderMapper.findVoById(id);
    }

    /**
     * 【状态流转分支】运维工程师驳回工单：
     * 仅允许未结束的工单（PENDING 或 IN_PROGRESS）-> REJECTED；终态工单禁止再次驳回。
     */
    @Transactional
    public WorkOrderVO reject(Long id, WorkOrderActionRequest req, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        if (!STATUS_PENDING.equals(existing.getStatus()) && !STATUS_IN_PROGRESS.equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "非法状态跳转：终态工单(" + existing.getStatus() + ")不允许再次驳回");
        }
        String remark = (req != null && req.handleRemark() != null && !req.handleRemark().isBlank())
                ? req.handleRemark().trim() : "故障信息不完整，已驳回";
        workOrderMapper.updateWorkflow(id, STATUS_REJECTED, loginUser.getUserId(), remark);
        return workOrderMapper.findVoById(id);
    }

    private BizWorkOrder requireOrder(Long id) {
        BizWorkOrder order = workOrderMapper.findById(id);
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "运维工单不存在");
        }
        return order;
    }

    /**
     * 【防水平越权核心方法】数据归属校验：
     * 原理：比如 operator1(id=3) 和 operator2(id=4) 都是 OPERATOR 角色，都有 order:delete 权限。
     * 如果 operator2 把请求 URL 改成 DELETE /api/work-orders/1（这是 operator1 建的单），
     * 这里比对 biz_work_order.creator_id (3) != loginUser.getUserId() (4)，立刻抛 403 拦截！
     */
    private void checkOwnership(BizWorkOrder order, LoginUser loginUser) {
        if (!loginUser.isAdmin() && !order.getCreatorId().equals(loginUser.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权操作他人创建的工单数据（防水平越权拦截）");
        }
    }
}
