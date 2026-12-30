package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.common.BusinessException;
import com.example.safety.dto.DeviceTypeReq;
import com.example.safety.dto.TreeNode;
import com.example.safety.entity.Device;
import com.example.safety.entity.DeviceType;
import com.example.safety.mapper.DeviceMapper;
import com.example.safety.mapper.DeviceTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DeviceTypeService extends ServiceImpl<DeviceTypeMapper, DeviceType> {
    private final DeviceMapper deviceMapper;

    public List<DeviceType> listOrdered() {
        return lambdaQuery().orderByAsc(DeviceType::getSortNo).orderByAsc(DeviceType::getId).list();
    }

    public List<TreeNode> tree() {
        List<DeviceType> all = listOrdered();
        Map<Long, TreeNode> nodes = new LinkedHashMap<>();
        for (DeviceType item : all) {
            TreeNode node = new TreeNode();
            node.setId(item.getId());
            node.setName(item.getName());
            node.setCode(item.getTypeCode());
            node.setParentId(item.getParentId() == null ? 0L : item.getParentId());
            node.setExtra(item.getDescription());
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

    public DeviceType create(DeviceTypeReq req) {
        validateParent(req.getParentId(), null);
        DeviceType entity = new DeviceType();
        copy(req, entity);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        return entity;
    }

    public DeviceType update(Long id, DeviceTypeReq req) {
        DeviceType entity = getById(id);
        if (entity == null) {
            throw new BusinessException(404, "设备类型不存在");
        }
        validateParent(req.getParentId(), id);
        copy(req, entity);
        entity.setUpdateTime(LocalDateTime.now());
        updateById(entity);
        return entity;
    }

    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(404, "设备类型不存在");
        }
        Long childCount = lambdaQuery().eq(DeviceType::getParentId, id).count();
        if (childCount > 0) {
            throw new BusinessException("该类型存在下级类型，请先删除下级类型");
        }
        Long deviceCount = deviceMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Device>()
                        .eq(Device::getTypeId, id));
        if (deviceCount > 0) {
            throw new BusinessException("该类型下存在设备，不能删除");
        }
        removeById(id);
    }

    private void validateParent(Long parentId, Long currentId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        if (currentId != null && parentId.equals(currentId)) {
            throw new BusinessException("上级类型不能选择自身");
        }
        if (getById(parentId) == null) {
            throw new BusinessException("上级类型不存在");
        }
        if (currentId != null) {
            Long cursor = parentId;
            while (cursor != null && cursor != 0L) {
                if (cursor.equals(currentId)) {
                    throw new BusinessException("不能将类型移动到自己的下级类型中");
                }
                DeviceType parent = getById(cursor);
                cursor = parent == null ? null : parent.getParentId();
            }
        }
    }

    private void copy(DeviceTypeReq req, DeviceType entity) {
        entity.setName(req.getName());
        entity.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        entity.setTypeCode(req.getTypeCode());
        entity.setIcon(req.getIcon());
        entity.setDescription(req.getDescription());
        entity.setSortNo(req.getSortNo());
        entity.setStatus(req.getStatus());
    }
}