package com.guilu.TaskConfig.TaskLog;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.thread.ThreadUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.guilu.Event.TaskExecutionEvent;
import com.guilu.Event.TaskGroupExecutionEvent;
import com.guilu.annotation.DynamicThreadPool;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.DispatchScheduledTask;
import com.guilu.domain.po.Task.TaskExecutionRecord;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.enums.TaskExecutionStatus;
import com.guilu.exception.GlobalException;
import com.guilu.instance.InstanceManager;
import com.guilu.serverClient.client.TaskClient;
import com.guilu.utils.JsonUtils;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;

@Slf4j
public class TaskExecutionLog {
    private final InstanceManager instanceManager;
    private final TaskClient taskClient;
    private final Path writePath;
    private final Integer logCapacity;
    public TaskExecutionLog(InstanceManager instanceManager, TaskClient taskClient,
                            Path writePath, Integer logCapacity){
        this.instanceManager = instanceManager;
        this.taskClient = taskClient;
        this.writePath = writePath;
        this.logCapacity = logCapacity;
        this.recordMap = Caffeine.newBuilder()
                .maximumSize(logCapacity)
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();
    }

    private static final DateTimeFormatter FILE_TS =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    @DynamicThreadPool
    private final ExecutorService recordThread = Executors.newCachedThreadPool();
    /**
     * 分为map与recordMap结构存储任务执行日志-map只存储一个任务最近的一次执行信息
     * queue用于存储各个任务的执行日志信息
     */
    private final Cache<String, TaskExecutionLogRecord> recordMap;
    private static final PriorityBlockingQueue<TaskExecutionLogRecord> logRecordQueue = new PriorityBlockingQueue<>(50,
            Comparator.comparingLong(TaskExecutionLogRecord::getRecordTime));


    @EventListener(TaskExecutionEvent.class)
    public void toWriteExecutionLog(TaskExecutionEvent event) {
        // 任务组内任务的执行结果由 TaskGroupManager 聚合，不进入单任务最近执行记录
        if (event.getTask() instanceof DispatchMFTask mfTask && mfTask.isGroupTask()) {
            return;
        }
        TaskExecutionLogRecord taskRecord = null;
        if (event.getTask() instanceof DispatchMFTask) {
            taskRecord = recordMfTask(event);
        } else if(event.getTask() instanceof DispatchScheduledTask){
            taskRecord = recordScheduledTask(event);
        } else {
            return;
        }

        if (logRecordQueue.size() >= logCapacity) {
            flushAsync();
        }
        TaskExecutionRecord taskExecution = taskRecord.getTaskExecution();
        String taskId = taskExecution.getTaskId();
        TaskExecutionLogRecord taskExecutionLogRecord = new TaskExecutionLogRecord(System.currentTimeMillis(), taskRecord.getTaskExecution());
        recordMap.put(taskId, taskExecutionLogRecord);
        logRecordQueue.offer(taskExecutionLogRecord);
    }

    /**
     * 根据taskId获取最近一次的执行记录
     * @param now - 执行前的开始时间
     */
    public TaskExecutionVo getTaskExecution(String taskId, long now){
        return getTaskExecution(taskId,3000,now);
    }
    public TaskExecutionVo getTaskExecution(String taskId, int timeout, long now) {
        long deadline = now + timeout;
        while (true) {
            TaskExecutionLogRecord red = recordMap.getIfPresent(taskId);
            if (red != null && red.getRecordTime() > now) {
                return toRes(red.getTaskExecution());
            }
            if (System.currentTimeMillis() >= deadline) {
                return null;
            }
            ThreadUtil.sleep(500);
        }
    }
    private TaskExecutionVo toRes(TaskExecutionRecord taskExecution){
        Function<TaskExecutionRecord, TaskExecutionVo> toRes = taskExecution.getStatus().getToRes();
        return toRes.apply(taskExecution);
    }
    @Scheduled(cron = "0 */5 * * * *")
    public void toPublishRecord(){
        List<TaskExecutionLogRecord> taskExecutionLogRecords = clearOldRecord();
        if(taskExecutionLogRecords.isEmpty()){
            return;
        }
        if(!publishRecord(taskExecutionLogRecords)){
            //发布失败重新写回数据
            writeRecord(taskExecutionLogRecords);
        }
    }
    private List<TaskExecutionLogRecord> clearOldRecord() {
        List<TaskExecutionLogRecord> all = new ArrayList<>();
        logRecordQueue.drainTo(all);

        long now = System.currentTimeMillis();
        long ttl = Duration.ofMinutes(5).toMillis();
        List<TaskExecutionLogRecord> expired = new ArrayList<>();
        List<TaskExecutionLogRecord> retain = new ArrayList<>();

        for (TaskExecutionLogRecord r : all) {
            if (now - r.getRecordTime() > ttl) expired.add(r);
            else retain.add(r);
        }
        retain.forEach(logRecordQueue::offer);
        return expired;
    }
    // 事件线程只调这个
    private void flushAsync() {
        List<TaskExecutionLogRecord> drained = new ArrayList<>();
        logRecordQueue.drainTo(drained);
        if (drained.isEmpty()) return;

        CompletableFuture.runAsync(() -> {
            if (!publishRecord(drained)) {
                writeRecord(drained);
            }
        }, recordThread);
    }
    public List<TaskExecutionLogRecord> getRecord(){
        return  logRecordQueue.stream().toList();
    }

    /**
     * 监听任务组执行结束事件并写入聚合记录。
     */
    @EventListener(TaskGroupExecutionEvent.class)
    public void onTaskGroupExecution(TaskGroupExecutionEvent event) {
        publishGroupRecord(event.getGroupId(), event.getHandler(), event.getStart(), event.getEnd(),
                event.getStatus(), event.getError(), event.getDurationRes());
    }

    /**
     * 任务组整体执行结束后写入一条聚合记录。
     * 不写入 recordMap，避免覆盖单任务的最近一次执行记录。
     */
    public void publishGroupRecord(Long groupId, String handler, LocalDateTime start, LocalDateTime end,
                                   TaskExecutionStatus status, Throwable error, String durationRes) {
        TaskExecutionRecord record = TaskExecutionRecord.builder()
                .taskId("GROUP:" + groupId)
                .groupId(String.valueOf(groupId))
                .handler(handler)
                .serviceName(instanceManager.getCurAppName())
                .instanceConfig(instanceManager.getCurInstanceConfig())
                .triggerType("TASK_GROUP")
                .startTime(start)
                .endTime(end)
                .durationMs(Duration.between(start, end).toMillis())
                .durationRes(durationRes)
                .status(status)
                .retryCount(0)
                .build();
        if (error != null) {
            setThrowable(record, error);
        }
        TaskExecutionLogRecord groupRecord = new TaskExecutionLogRecord(System.currentTimeMillis(), record);
        if (logRecordQueue.size() >= logCapacity) {
            flushAsync();
        }
        logRecordQueue.offer(groupRecord);
    }
    public boolean publishRecord(List<TaskExecutionLogRecord> record){
        try {
            return taskClient.recordTaskExecution(record);
        } catch (Exception e){
            return  false;
        }
    }
    /**
     * 容器结束前进行所有记录的归档操作
     */
    @PreDestroy
    public void stop() {
        try {
            if (logRecordQueue.isEmpty()) {
                return;
            }
            List<TaskExecutionLogRecord> snapshot = new ArrayList<>(logRecordQueue.size());
            logRecordQueue.drainTo(snapshot);
            if (!publishRecord(snapshot)) {
                writeRecord(snapshot);
            }
        } catch (Throwable t) {
            log.error("关闭时任务执行记录处理失败，已忽略", t);
        } finally {
            //关闭线程池
            recordThread.shutdown();
            try {
                if (!recordThread.awaitTermination(5, TimeUnit.SECONDS)) {
                    recordThread.shutdownNow();
                }
            } catch (InterruptedException e) {
                //抛出异常后直接关闭
                Thread.currentThread().interrupt();
            }
        }
    }
    private void writeRecord(List<TaskExecutionLogRecord> snapshot){
        try {
            String ts = LocalDateTime.now().format(FILE_TS);            // yyyyMMdd_HHmmss
            String safeInstanceConfig = sanitizeFileName(instanceManager.getCurInstanceConfig());
            Path target = Paths.get(writePath + "/" + safeInstanceConfig + "_" + ts + ".json");
            File file = FileUtil.touch(target.toFile());
            FileUtil.appendString(
                    JsonUtils.parse(snapshot).toJSONString(4),
                    file,
                    StandardCharsets.UTF_8);
            log.info("任务执行记录数据库持久化失败，回退写入文件:{}", target.toAbsolutePath());
        } catch (Throwable t) {
            log.error("日志记录文件写入失败，放弃本次回退", t);
        }
    }
    private String sanitizeFileName(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "unknown";
        }
        return raw.replaceAll("[\\\\/:*?\"<>|@\\s]", "_");
    }
    private TaskExecutionLogRecord recordMfTask(TaskExecutionEvent event){
        DispatchMFTask task = (DispatchMFTask) event.getTask();
        TaskExecutionRecord taskExecution = commonTaskExecution(event);
        taskExecution.setTriggerType(task.getTriggerType().getHandlerType());
        taskExecution.setTaskId(task.getTaskId());
        taskExecution.setGroupId(task.getGroup());

        return new TaskExecutionLogRecord(System.currentTimeMillis(), taskExecution);
    }
    private TaskExecutionLogRecord recordScheduledTask(TaskExecutionEvent event){
        TaskExecutionRecord taskExecution = commonTaskExecution(event);
        DispatchScheduledTask task = (DispatchScheduledTask)event.getTask();
        taskExecution.setTriggerType("spring scheduled");
        taskExecution.setTaskId(task.getTaskId());
        return new TaskExecutionLogRecord(System.currentTimeMillis(), taskExecution);
    }
    private TaskExecutionRecord commonTaskExecution(TaskExecutionEvent event){
        LocalDateTime end = event.getEnd();
        LocalDateTime start = event.getStart();
        Throwable throwable = event.getThrowable();
        Object invokeRes = event.getInvokeRes();
        String curService = instanceManager.getCurAppName();
        String curInstanceConfig = instanceManager.getCurInstanceConfig();
        long durationMs = Duration.between(start, end).toMillis();
        Object handler = event.getHandler();
        String method = event.getMethod();
        TaskExecutionRecord taskExecution = TaskExecutionRecord.builder()
                .startTime(start)
                .endTime(end)
                .durationMs(durationMs)
                .handler(handler.getClass().getName() + "#" + method)
                .serviceName(curService)
                .instanceConfig(curInstanceConfig)
                .status(getStatus(throwable))
                .durationRes(invokeRes != null ? JsonUtils.parse(invokeRes).toJSONString(0) : "")
                .build();
        setThrowable(taskExecution, throwable);

        return taskExecution;
    }
    private static TaskExecutionStatus getStatus(Throwable throwable){
        if(throwable == null){
            return TaskExecutionStatus.SUCCESS;
        } else {
            return TaskExecutionStatus.ERROR;
        }
    }
    private static void setThrowable(TaskExecutionRecord taskExecution,Throwable throwable) {
        if(throwable != null){
            taskExecution.setErrorMessage(throwable.getMessage());
            if(throwable instanceof GlobalException e){
                taskExecution.setErrorCode(e.getCode());
            }
        }
    }
}
