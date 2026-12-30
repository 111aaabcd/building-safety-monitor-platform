package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.dto.DeviceLocationReq;
import com.example.safety.dto.TreeNode;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceLocation;
import com.example.safety.mapper.DeviceLocationMapper;
import com.example.safety.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DeviceLocationService extends ServiceImpl<DeviceLocationMapper, DeviceLocation> {
    private final DeviceMapper deviceMapper;

    public List<DeviceLocation> listOrdered() {
        return lambdaQuery().orderByAsc(DeviceLocation::getSortNo).orderByAsc(DeviceLocation::getId).list();
    }

    public List<TreeNode> tree() {
        List<DeviceLocation> all = listOrdered();
        Map<Long, TreeNode> nodes = new LinkedHashMap<>();
        for (DeviceLocation item : all) {
            TreeNode node = new TreeNode();
            node.setId(item.getId());
            node.setName(item.getName());
            node.setCode(item.getLocationCode());
            node.setParentId(item.getParentId() == null ? 0L : item.getParentId());
            node.setExtra(item.getAddress());
            node.setSortNo(item.getSortNo());
            node.setStatus(item.getStatus());
            nodes.put(item.getId(), node);
        }
        List<TreeNode> roots = new ArrayList<>();
        for (TreeNode node : nodes.values()) {
            TreeNode parent = nodes.get(node.getParentId());
            if (parent == null || node.getParentId() == 0L) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    public DeviceLocation create(DeviceLocationReq req) {
        validateParent(req.getParentId(), null);
        DeviceLocation entity = new DeviceLocation();
        copy(req, entity);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        return entity;
    }

    public DeviceLocation update(Long id, DeviceLocationReq req) {
        DeviceLocation entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "区域不存在");
        }
        if (id.equals(req.getParentId())) {
            throw new BusinessException("上级区域不能选择自身");
        }
        validateParent(req.getParentId(), id);
        copy(req, entity);
        entity.setUpdateTime(LocalDateTime.now());
        updateById(entity);
        return entity;
    }

    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(404, "区域不存在");
        }
        Long childCount = lambdaQuery().eq(DeviceLocation::getParentId, id).count();
        if (childCount > 0) {
            throw new BusinessException("该区域存在下级区域，请先删除下级区域");
        }
        Long deviceCount = deviceMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Device>()
                        .eq(Device::getLocationId, id));
        if (deviceCount > 0) {
            throw new BusinessException("该区域下存在设备，不能删除");
        }
        removeById(id);
    }

    private void validateParent(Long parentId, Long currentId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        if (currentId != null && parentId.equals(currentId)) {
            throw new BusinessException("上级区域不能选择自身");
        }
        if (getById(parentId) == null) {
            throw new BusinessException("上级区域不存在");
        }
        if (currentId != null) {
            Long cursor = parentId;
            while (cursor != null && cursor != 0L) {
                if (cursor.equals(currentId)) {
                    throw new BusinessException("不能将区域移动到自己的下级区域中");
                }
                DeviceLocation parent = getById(cursor);
                cursor = parent == null ? null : parent.getParentId();
            }
        }
    }

    private void copy(DeviceLocationReq req, DeviceLocation entity) {
        entity.setName(req.getName());
        entity.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        entity.setLocationCode(req.getLocationCode());
        entity.setAddress(req.getAddress());
        entity.setSortNo(req.getSortNo());
        entity.setStatus(req.getStatus());
    }
}