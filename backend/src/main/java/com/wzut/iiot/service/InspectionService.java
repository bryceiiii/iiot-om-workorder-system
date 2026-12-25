package com.wzut.iiot.service;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.dto.BusinessDtos.InspectionCreateRequest;
import com.wzut.iiot.entity.BizInspectionLog;
import com.wzut.iiot.mapper.DeviceMapper;
import com.wzut.iiot.mapper.InspectionMapper;
import com.wzut.iiot.security.LoginUser;
import com.wzut.iiot.vo.ViewObjects.InspectionVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InspectionService {

    private final InspectionMapper inspectionMapper;
    private final DeviceMapper deviceMapper;

    public InspectionService(InspectionMapper inspectionMapper, DeviceMapper deviceMapper) {
        this.inspectionMapper = inspectionMapper;
        this.deviceMapper = deviceMapper;
    }

    public PageResult<InspectionVO> listPage(Long deviceId, String result, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<InspectionVO> records = inspectionMapper.findVoPage(deviceId, result, safeSize, offset);
        long total = inspectionMapper.countPage(deviceId, result);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    @Transactional
    public InspectionVO create(InspectionCreateRequest req, LoginUser loginUser) {
        if (deviceMapper.findById(req.deviceId()) == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "关联的工业设备不存在");
        }
        BizInspectionLog log = new BizInspectionLog();
        log.setDeviceId(req.deviceId());
        log.setInspectorId(loginUser.getUserId());
        log.setResult(req.result() == null ? "NORMAL" : req.result());
        log.setTemperature(req.temperature());
        log.setDetail(req.detail().trim());
        inspectionMapper.insert(log);
        return inspectionMapper.findVoById(log.getId());
    }

    @Transactional
    public void delete(Long id, LoginUser loginUser) {
        BizInspectionLog existing = inspectionMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "点检记录不存在");
        }
        if (!loginUser.isAdmin() && !existing.getInspectorId().equals(loginUser.getUserId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权删除他人创建的点检记录");
        }
        inspectionMapper.deleteById(id);
    }
}
