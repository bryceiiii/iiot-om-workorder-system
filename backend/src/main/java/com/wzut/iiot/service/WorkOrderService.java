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
 * 运维工单核心业务服务：
 * - 实现「车间操作员提交(PENDING) -> 运维工程师接单(IN_PROGRESS) -> 完工验收(COMPLETED) / 驳回(REJECTED)」跨角色状态流转；
 * - 严格拦截任何非法状态跳转（返回 400）；
 * - 对普通用户的修改/删除实施数据归属校验（防水平越权，返回 403）。
 */
@Service
public class WorkOrderService {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_REJECTED = "REJECTED";

    private final WorkOrderMapper workOrderMapper;
    private final DeviceMapper deviceMapper;

    public WorkOrderService(WorkOrderMapper workOrderMapper, DeviceMapper deviceMapper) {
        this.workOrderMapper = workOrderMapper;
        this.deviceMapper = deviceMapper;
    }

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

    @Transactional
    public WorkOrderVO create(WorkOrderCreateRequest req, LoginUser loginUser) {
        if (deviceMapper.findById(req.deviceId()) == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "关联的工业设备不存在");
        }
        String orderNo = "WO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999);

        BizWorkOrder order = new BizWorkOrder();
        order.setOrderNo(orderNo);
        order.setDeviceId(req.deviceId());
        order.setTitle(req.title().trim());
        order.setFaultDesc(req.faultDesc().trim());
        order.setPriority(req.priority() == null ? "MEDIUM" : req.priority());
        order.setStatus(STATUS_PENDING);
        order.setCreatorId(loginUser.getUserId());
        order.setHandleRemark("");
        workOrderMapper.insert(order);
        return workOrderMapper.findVoById(order.getId());
    }

    /**
     * 修改工单：普通用户仅允许修改本人提交且处于 PENDING 状态的工单（防水平越权）
     */
    @Transactional
    public WorkOrderVO update(Long id, WorkOrderUpdateRequest req, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        checkOwnership(existing, loginUser);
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
     * 删除工单：普通用户仅允许删除本人提交且处于 PENDING 状态的工单（防水平越权）
     */
    @Transactional
    public void delete(Long id, LoginUser loginUser) {
        BizWorkOrder existing = requireOrder(id);
        checkOwnership(existing, loginUser);
        if (!loginUser.isAdmin() && !STATUS_PENDING.equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "工单已进入处理或终态，普通用户不可删除");
        }
        workOrderMapper.deleteById(id);
    }

    /**
     * 工程师接单：仅允许 PENDING -> IN_PROGRESS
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
        deviceMapper.updateStatus(existing.getDeviceId(), "FAULT");
        return workOrderMapper.findVoById(id);
    }

    /**
     * 工程师完工验收：仅允许 IN_PROGRESS -> COMPLETED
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
        deviceMapper.updateStatus(existing.getDeviceId(), "RUNNING");
        return workOrderMapper.findVoById(id);
    }

    /**
     * 工程师驳回工单：仅允许 PENDING 或 IN_PROGRESS -> REJECTED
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
     * 数据归属校验（防水平越权）：非超级管理员只能操作自己创建的工单
     */
    private void checkOwnership(BizWorkOrder order, LoginUser loginUser) {
        if (!loginUser.isAdmin() && !order.getCreatorId().equals(loginUser.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权操作他人创建的工单数据（防水平越权拦截）");
        }
    }
}
