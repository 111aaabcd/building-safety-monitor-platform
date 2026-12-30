package com.example.safety.controller.environment;

import com.example.safety.common.BPage;
import com.example.safety.common.Result;
import com.example.safety.entity.environment.SpraySystem;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.entity.environment.param.SpraySystemParam;
import com.example.safety.entity.environment.param.SprayTaskParam;
import com.example.safety.scheduledtasks.SprayTaskScheduler;
import com.example.safety.service.SpraySystemService;
import com.example.safety.service.SprayTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 任务 5-3 自动喷淋管理接口：喷淋记录分页查询、喷淋任务配置分页查询/保存/删除。
 */
@RestController
@RequestMapping({"/spraySystem", "/api/spraySystem"})
@RequiredArgsConstructor
public class SpraySystemController {
    private final SpraySystemService spraySystemService;
    private final SprayTaskService sprayTaskService;
    private final SprayTaskScheduler sprayTaskScheduler;

    @PostMapping("/list")
    public Result<BPage<SpraySystem>> list(@RequestBody(required = false) SpraySystemParam spraySystemParam) {
        return Result.ok(spraySystemService.selectByPage(spraySystemParam));
    }

    @PostMapping("/taskList")
    public Result<BPage<SprayTask>> taskList(@RequestBody(required = false) SprayTaskParam sprayTaskParam) {
        return Result.ok(sprayTaskService.selectTaskByPage(sprayTaskParam));
    }

    @RequestMapping(value = {"/update", "/save"}, method = {RequestMethod.POST, RequestMethod.PUT})
    public Result<Boolean> save(@RequestBody SprayTask sprayTask) {
        SprayTask saved = sprayTaskService.saveTask(sprayTask);
        // 任务配置变更后取消旧的定时动作；启用且即将执行的任务会立即重新调度
        sprayTaskScheduler.onTaskChanged(saved.getId());
        return Result.ok(true);
    }

    @RequestMapping(value = "/delete", method = {RequestMethod.POST, RequestMethod.DELETE})
    public Result<Boolean> delete(@RequestBody(required = false) SprayTask sprayTask,
                                  @RequestParam(value = "id", required = false) Integer id) {
        Integer taskId = sprayTask != null && sprayTask.getId() != null ? sprayTask.getId() : id;
        boolean removed = sprayTaskService.deleteTask(taskId);
        sprayTaskScheduler.cancelTask(taskId);
        return Result.ok(removed);
    }
}