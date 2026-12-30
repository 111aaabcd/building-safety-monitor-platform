package com.example.safety.controller.build;

import com.example.safety.common.BPage;
import com.example.safety.common.Result;
import com.example.safety.entity.build.ElevatorData;
import com.example.safety.entity.build.ElevatorInfo;
import com.example.safety.entity.build.ElevatorWorkInfo;
import com.example.safety.entity.build.MonitorPointAlert;
import com.example.safety.entity.build.param.ElevatorInfoParam;
import com.example.safety.entity.build.param.MonitorPointAlertParam;
import com.example.safety.service.ElevatorDataService;
import com.example.safety.service.ElevatorInfoService;
import com.example.safety.service.ElevatorWorkInfoService;
import com.example.safety.service.MonitorPointAlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 任务 4-1 升降机接口：设备列表、实时数据、报警概览、工作循环记录、历史数据。
 * 说明：路径中的 id 均为设备资产 ID（assetId = device.id）。
 */
@RestController
@RequestMapping({"/elevator", "/api/elevator"})
@RequiredArgsConstructor
public class ElevatorController {
    private final ElevatorInfoService elevatorInfoService;
    private final ElevatorDataService elevatorDataService;
    private final ElevatorWorkInfoService elevatorWorkInfoService;
    private final MonitorPointAlertService monitorPointAlertService;

    @PostMapping("/selectAllElevator")
    public Result<List<ElevatorInfo>> selectAllElevator() {
        return Result.ok(elevatorInfoService.getAllElevator());
    }

    @PostMapping("/getData/{id}")
    public Result<List<ElevatorData>> getElevatorInfo(@PathVariable("id") Integer id) {
        return Result.ok(elevatorDataService.getData(id));
    }

    @PostMapping("/getElevatorAlarmInfo/{id}")
    public Result<Map<String, Object>> getElevatorAlarmInfo(@PathVariable("id") Integer id) {
        Map<String, Object> map = elevatorDataService.getAlarmInfo(id);
        if (map == null) {
            return Result.error(500, "数据不存在");
        }
        return Result.ok(map);
    }

    @PostMapping("/workList")
    public Result<BPage<ElevatorWorkInfo>> getWorkList(@RequestBody(required = false) ElevatorInfoParam elevatorInfoParam) {
        return Result.ok(elevatorWorkInfoService.pageWork(elevatorInfoParam));
    }

    @PostMapping("/dataList")
    public Result<BPage<ElevatorData>> getHistoryData(@RequestBody(required = false) ElevatorInfoParam elevatorInfoParam) {
        return Result.ok(elevatorDataService.pageHistory(elevatorInfoParam));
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