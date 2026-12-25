package com.wzut.iiot.service;

import com.wzut.iiot.common.BusinessException;
import com.wzut.iiot.common.PageResult;
import com.wzut.iiot.dto.BusinessDtos.DeviceSaveRequest;
import com.wzut.iiot.entity.BizDevice;
import com.wzut.iiot.mapper.DeviceMapper;
import com.wzut.iiot.vo.ViewObjects.DeviceVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;

    public DeviceService(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    public PageResult<DeviceVO> listPage(String keyword, String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<DeviceVO> records = deviceMapper.findPage(keyword, status, safeSize, offset)
                .stream()
                .map(this::toVO)
                .toList();
        long total = deviceMapper.countPage(keyword, status);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public DeviceVO getById(Long id) {
        BizDevice device = deviceMapper.findById(id);
        if (device == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "工业设备不存在");
        }
        return toVO(device);
    }

    @Transactional
    public DeviceVO create(DeviceSaveRequest req) {
        String code = req.deviceCode().trim();
        if (deviceMapper.findByCode(code) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "设备编号已存在: " + code);
        }
        BizDevice device = new BizDevice();
        device.setDeviceCode(code);
        device.setDeviceName(req.deviceName().trim());
        device.setModel(req.model() == null ? "" : req.model().trim());
        device.setWorkshop(req.workshop().trim());
        device.setStatus(req.status() == null ? "RUNNING" : req.status());
        deviceMapper.insert(device);
        return toVO(deviceMapper.findById(device.getId()));
    }

    @Transactional
    public DeviceVO update(Long id, DeviceSaveRequest req) {
        BizDevice existing = deviceMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "工业设备不存在");
        }
        String code = req.deviceCode().trim();
        BizDevice byCode = deviceMapper.findByCode(code);
        if (byCode != null && !byCode.getId().equals(id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "设备编号已被其他设备占用");
        }
        existing.setDeviceCode(code);
        existing.setDeviceName(req.deviceName().trim());
        existing.setModel(req.model() == null ? "" : req.model().trim());
        existing.setWorkshop(req.workshop().trim());
        existing.setStatus(req.status() == null ? existing.getStatus() : req.status());
        deviceMapper.update(existing);
        return toVO(deviceMapper.findById(id));
    }

    @Transactional
    public void delete(Long id) {
        if (deviceMapper.findById(id) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "工业设备不存在");
        }
        deviceMapper.deleteById(id);
    }

    private DeviceVO toVO(BizDevice d) {
        return new DeviceVO(d.getId(), d.getDeviceCode(), d.getDeviceName(),
                d.getModel(), d.getWorkshop(), d.getStatus(), d.getCreatedAt(), d.getUpdatedAt());
    }
}
