package com.example.safety.controller.build;

import com.example.safety.common.BPage;
import com.example.safety.common.Result;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.TowerData;
import com.example.safety.entity.build.TowerInfo;
import com.example.safety.entity.build.TowerWorkInfo;
import com.example.safety.entity.build.param.MonitorPointAlertParam;
import com.example.safety.entity.build.param.TowerInfoParam;
import com.example.safety.service.MonitorPointAlertService;
import com.example.safety.service.TowerDataService;
import com.example.safety.service.TowerInfoService;
import com.example.safety.service.TowerWorkInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 任务 4-1 塔吊接口：设备列表、实时数据、工作状态概览、报警概览、历史工作/数据/报警。
 * 说明：路径中的 id 均为设备资产 ID（assetId = device.id）。
 */
@RestController
@RequestMapping({"/tower", "/api/tower"})
@RequiredArgsConstructor
public class TowerController {
    private final TowerInfoService towerInfoService;
    private final TowerDataService towerDataService;
    private final TowerWorkInfoService towerWorkInfoService;
    private final MonitorPointAlertService monitorPointAlertService;

    @PostMapping("/selectAllTower")
    public Result<List<TowerInfo>> selectAllTower() {
        return Result.ok(towerInfoService.getTowerList());
    }

    @PostMapping("/getData/{id}")
    public Result<List<TowerData>> getTowerData(@PathVariable("id") Integer id) {
        List<TowerData> data = towerDataService.getData(id);
        if (data == null || data.isEmpty()) {
            return Result.error(500, "数据不存在");
        }
        return Result.ok(data);
    }

    @PostMapping("/getTowerWorkInfo/{id}")
    public Result<Map<String, Object>> getTowerWorkInfo(@PathVariable("id") Integer id) {
        Map<String, Object> map = towerDataService.getWorkInfo(id);
        if (map == null) {
            return Result.error(500, "数据不存在");
        }
        return Result.ok(map);
    }

    @PostMapping("/getTowerAlarmInfo/{id}")
    public Result<Map<String, Object>> getTowerAlarmInfo(@PathVariable("id") Integer id) {
        Map<String, Object> map = towerDataService.getAlarmInfo(id);
        if (map == null) {
            return Result.error(500, "数据不存在");
        }
        return Result.ok(map);
    }

    @PostMapping("/workList")
    public Result<BPage<TowerWorkInfo>> getWorkList(@RequestBody(required = false) TowerInfoParam towerInfoParam) {
        return Result.ok(towerWorkInfoService.pageWork(towerInfoParam));
    }

    @PostMapping("/dataList")
    public Result<BPage<TowerData>> getHistoryData(@RequestBody(required = false) TowerInfoParam towerInfoParam) {
        return Result.ok(towerDataService.pageHistory(towerInfoParam));
    }

    @PostMapping("/alarmList")
    public Result<BPage<MonitorPointAlert>> getAlarmList(@RequestBody(required = false) MonitorPointAlertParam param) {
        MonitorPointAlertParam query = param == null ? new MonitorPointAlertParam() : param;
        if (query.getEquipmentId() == null && query.getAssetId() != null) {
            query.setEquipmentId(query.getAssetId());
        }
        return Result.ok(monitorPointAlertService.selectPage(query));
    }
}