package com.example.safety.scheduledtasks;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.safety.entity.environment.SprayTask;
import com.example.safety.mapper.SprayTaskMapper;
import com.example.safety.tcp.SpraySystemDataProcessService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * 任务 5-4 喷淋任务调度器：
 * 每 30 分钟扫描一次启用且 next_time 落在 [now, now+30min] 窗口内的喷淋任务，
 * 为该次执行精确调度“开启”（next_time）与“关闭”（next_time + duration 分钟）两个动作；
 * 调度时保留 next_time 为该次实际执行时间，用 scheduledTasks 去重；关闭动作执行后由下一次扫描滚动 next_time 到下一周期。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SprayTaskScheduler {
    /** 扫描间隔（30 分钟）的毫秒数。 */
    public static final long SCAN_INTERVAL_MS = 30 * 60 * 1000L;

    private final SprayTaskMapper sprayTaskMapper;
    private final SpraySystemDataProcessService spraySystemDataProcessService;

    /** taskId -> 本轮已调度的开启/关闭 Future，便于任务修改或删除时取消。 */
    private final Map<Integer, List<ScheduledFuture<?>>> scheduledTasks = new ConcurrentHashMap<>();

    private ThreadPoolTaskScheduler taskScheduler;

    @PostConstruct
    public void init() {
        taskScheduler = new ThreadPoolTaskScheduler();
        taskScheduler.setPoolSize(2);
        taskScheduler.setThreadNamePrefix("spray-task-");
        taskScheduler.setWaitForTasksToCompleteOnShutdown(true);
        taskScheduler.setAwaitTerminationSeconds(5);
        taskScheduler.initialize();
    }

    @PreDestroy
    public void shutdown() {
        if (taskScheduler != null) {
            taskScheduler.shutdown();
        }
    }

    /** 每 30 分钟扫描一次任务（启动后 5 秒进行首次扫描）。 */
    @Scheduled(fixedDelayString = "${app.spray.scan-interval-ms:1800000}",
            initialDelayString = "${app.spray.scan-initial-delay-ms:5000}")
    public void scanAndScheduleTasks() {
        Date now = new Date();
        Date windowEnd = new Date(now.getTime() + SCAN_INTERVAL_MS);
        List<SprayTask> tasks = sprayTaskMapper.selectList(new LambdaQueryWrapper<SprayTask>()
                .eq(SprayTask::getIsEnable, "1")
                .le(SprayTask::getNextTime, windowEnd));
        log.info("开始扫描喷淋任务，时间窗口内待处理 {} 条任务", tasks.size());
        for (SprayTask task : tasks) {
            try {
                trySchedule(task, now, windowEnd);
            } catch (Exception ex) {
                log.error("喷淋任务[{}]调度失败：{}", task.getId(), ex.getMessage(), ex);
            }
        }
    }

    /**
     * 任务新增/修改/启停后由控制层调用：取消旧调度，如新配置即将执行则立即尝试调度。
     */
    public void onTaskChanged(Integer taskId) {
        if (taskId == null) {
            return;
        }
        cancelTask(taskId);
        SprayTask task = sprayTaskMapper.selectById(taskId);
        if (task == null || !"1".equals(task.getIsEnable())) {
            return;
        }
        Date now = new Date();
        Date windowEnd = new Date(now.getTime() + SCAN_INTERVAL_MS);
        try {
            trySchedule(task, now, windowEnd);
        } catch (Exception ex) {
            log.error("喷淋任务[{}]变更后调度失败：{}", taskId, ex.getMessage(), ex);
        }
    }

    /** 取消某个任务当前已注册的定时动作。 */
    public void cancelTask(Integer taskId) {
        List<ScheduledFuture<?>> futures = scheduledTasks.remove(taskId);
        if (futures != null) {
            for (ScheduledFuture<?> future : futures) {
                future.cancel(false);
            }
        }
    }

    void trySchedule(SprayTask task, Date now, Date windowEnd) {
        if (task == null || task.getId() == null || !"1".equals(task.getIsEnable())) {
            return;
        }
        if (scheduledTasks.containsKey(task.getId())) {
            return;
        }
        Date nextTime = task.getNextTime();
        if (nextTime == null) {
            nextTime = calculateNextExecutionTime(task.getStartTime(), now, task.getCycle(), task.getCycleUnit());
            task.setNextTime(nextTime);
            sprayTaskMapper.updateById(task);
        }
        if (nextTime.before(now)) {
            // 已错过执行时间：按周期滚动到当前时间之后的最近一次
            nextTime = calculateNextExecutionTime(task.getStartTime(), now, task.getCycle(), task.getCycleUnit());
            task.setNextTime(nextTime);
            sprayTaskMapper.updateById(task);
            if (nextTime.after(windowEnd)) {
                return;
            }
        }
        if (nextTime.after(windowEnd)) {
            return;
        }
        // 保留数据库 next_time 为该次实际执行时间；执行期间由 scheduledTasks 去重，关闭动作执行后再由下一次扫描滚动到下一周期
        Date startAt = nextTime;
        Date endAt = new Date(nextTime.getTime() + task.getDuration() * 60L * 1000L);
        List<ScheduledFuture<?>> futures = new ArrayList<>();

        ScheduledFuture<?> openFuture = taskScheduler.schedule(() -> {
            try {
                log.info("喷淋任务[{}]到达开启时间 {}，开始开启位置 {} 的喷淋设备",
                        task.getId(), startAt, task.getLocationId());
                spraySystemDataProcessService.processTaskSpray(task, 1);
            } catch (Exception ex) {
                log.error("喷淋任务[{}]开启执行失败：{}", task.getId(), ex.getMessage(), ex);
            }
        }, startAt);
        if (openFuture != null) {
            futures.add(openFuture);
        }

        ScheduledFuture<?> closeFuture = taskScheduler.schedule(() -> {
            try {
                log.info("喷淋任务[{}]到达关闭时间 {}，开始关闭位置 {} 的喷淋设备",
                        task.getId(), endAt, task.getLocationId());
                spraySystemDataProcessService.processTaskSpray(task, 0);
            } catch (Exception ex) {
                log.error("喷淋任务[{}]关闭执行失败：{}", task.getId(), ex.getMessage(), ex);
            } finally {
                scheduledTasks.remove(task.getId());
            }
        }, endAt);
        if (closeFuture != null) {
            futures.add(closeFuture);
        }

        if (!futures.isEmpty()) {
            scheduledTasks.put(task.getId(), futures);
        }
        log.info("喷淋任务[{}]已调度：开启时间 {}，关闭时间 {}", task.getId(), startAt, endAt);
    }

    /**
     * 计算 currentTime 之后（严格晚于）最近一次执行时间：
     * 若还未到首次启动时间则直接返回启动时间；否则按 MINUTES/HOURS/DAYS/WEEKS/MONTHS 周期滚动。
     */
    public static Date calculateNextExecutionTime(Date startTime, Date currentTime, long interval, String timeUnit) {
        if (startTime == null || currentTime == null) {
            throw new IllegalArgumentException("startTime and currentTime are required");
        }
        if (interval <= 0) {
            throw new IllegalArgumentException("interval must be positive");
        }
        if (timeUnit == null) {
            throw new IllegalArgumentException("Unsupported time unit: null");
        }
        if (startTime.after(currentTime)) {
            return startTime;
        }
        switch (timeUnit.toUpperCase()) {
            case "MINUTES":
                return fixedIntervalTime(startTime, currentTime, interval, 60_000L);
            case "HOURS":
                return fixedIntervalTime(startTime, currentTime, interval, 60L * 60_000L);
            case "DAYS":
                return fixedIntervalTime(startTime, currentTime, interval, 24L * 60L * 60_000L);
            case "WEEKS":
                return calendarBasedTime(startTime, currentTime, interval, Calendar.DATE, 7);
            case "MONTHS":
                return calendarBasedTime(startTime, currentTime, interval, Calendar.MONTH, 1);
            default:
                throw new IllegalArgumentException("Unsupported time unit: " + timeUnit);
        }
    }

    private static Date fixedIntervalTime(Date startTime, Date currentTime, long interval, long unitMillis) {
        long start = startTime.getTime();
        long intervalMillis = interval * unitMillis;
        long elapsed = Math.max(0, (currentTime.getTime() - start) / intervalMillis);
        Date next = new Date(start + (elapsed + 1) * intervalMillis);
        while (!next.after(currentTime)) {
            next = new Date(next.getTime() + intervalMillis);
        }
        return next;
    }

    private static Date calendarBasedTime(Date startTime, Date currentTime, long interval,
                                          int calendarField, int fieldMultiplier) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(startTime);
        while (!cal.getTime().after(currentTime)) {
            cal.add(calendarField, (int) (interval * fieldMultiplier));
            if (cal.getTimeInMillis() <= startTime.getTime()) {
                // 防御极端参数导致死循环
                cal.setTime(currentTime);
                cal.add(calendarField, (int) interval);
                break;
            }
        }
        return cal.getTime();
    }
}