package com.guilu.manager;

import com.guilu.domain.DispatchMFTask;
import com.guilu.enums.TaskStatus;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.utils.ObjectUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerKey;
import org.quartz.impl.StdSchedulerFactory;
import org.springframework.context.SmartLifecycle;

import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RequiredArgsConstructor
public class MfSchedulerManager implements SmartLifecycle {
    public static final String DEFAULT = "DEFAULT";

    public record SchedulerSpec(String threadName, Integer threadCount, Long misfireThresholdMs) {
        public static final SchedulerSpec DEFAULT_SPEC =
                new SchedulerSpec("org.quartz.simpl.SimpleThreadPool", 10, 6000_0L);
    }

    /** 同时携带调度器名称和实例，避免用 Map 传递单个键值。 */
    public record SchedulerRef(String name, Scheduler scheduler) {
    }

    private final Map<String, SchedulerSpec> specs;
    private final Map<String, Scheduler> schedulers = new ConcurrentHashMap<>();
    private volatile boolean running;

    public SchedulerRef get(String name) {
        String key = normalize(name);
        Scheduler scheduler = schedulers.computeIfAbsent(key, this::create);
        return new SchedulerRef(key, scheduler);
    }

    public SchedulerRef get() {
        return get(null);
    }

    private String normalize(String name) {
        return (name == null || name.isBlank()) ? DEFAULT : name;
    }

    private SchedulerSpec resolveSpec(String name) {
        SchedulerSpec spec = specs.get(name);
        if (spec == null) {
            for (Map.Entry<String, SchedulerSpec> entry : specs.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name)) {
                    spec = entry.getValue();
                    break;
                }
            }
        }
        return spec != null ? spec : SchedulerSpec.DEFAULT_SPEC;
    }

    public Scheduler create(String name, SchedulerSpec spec) {
        if (ObjectUtils.isEmpty(spec)) {
            throw new BadDataException("执行配置禁止为空");
        }
        try {
            Properties p = getProperties(name, spec);
            // 只创建调度器，不启动；由 schedule()/startAll() 决定启动时机
            return new StdSchedulerFactory(p).getScheduler();
        } catch (SchedulerException e) {
            throw new TaskException("创建调度器失败: " + name, e);
        }
    }

    private Scheduler create(String name) {
        return create(name, resolveSpec(name));
    }

    private static Properties getProperties(String name, SchedulerSpec spec) {
        Properties p = new Properties();
        p.setProperty("org.quartz.scheduler.instanceName", "mf-" + name);
        // 同一 JVM 中多个调度器必须使用自动实例 ID，否则会互相干扰
        p.setProperty("org.quartz.scheduler.instanceId", "AUTO");
        p.setProperty("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool");
        p.setProperty("org.quartz.threadPool.threadNamePrefix", "mf-" + name + "-worker");
        p.setProperty("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore");
        p.setProperty("org.quartz.jobStore.misfireThreshold",
                String.valueOf(spec.misfireThresholdMs() == null ? 60_000L : spec.misfireThresholdMs()));
        // threadCount 必须始终设置：SimpleThreadPool 在线程数 <= 0 时会启动失败
        p.setProperty("org.quartz.threadPool.threadCount",
                String.valueOf(spec.threadCount() == null ? 10 : spec.threadCount()));
        // threadName 仅用于覆盖线程池实现类
        if (StringUtils.isNotBlank(spec.threadName())) {
            p.setProperty("org.quartz.threadPool.class", spec.threadName());
        }
        return p;
    }

    /**
     * 登记任务并确保调度器已启动。该方法是任务进入 Quartz 的唯一入口。
     */
    public void schedule(DispatchMFTask task, JobDetail job, Trigger trigger) {
        try {
            Scheduler scheduler = task.getScheduler();
            String schedulerName = task.getSchedulerType();
            if (scheduler == null) {
                SchedulerRef ref = get(schedulerName);
                scheduler = ref.scheduler();
                schedulerName = ref.name();
            }
            JobKey jobKey = job.getKey();
            if (!scheduler.checkExists(jobKey)) {
                scheduler.scheduleJob(job, trigger);
            } else {
                // 重复执行/重复注册时更新触发器，而不是报 ObjectAlreadyExistsException
                TriggerKey triggerKey = trigger.getKey();
                if (scheduler.checkExists(triggerKey)) {
                    scheduler.rescheduleJob(triggerKey, trigger);
                } else {
                    scheduler.scheduleJob(trigger);
                }
            }
            if (!scheduler.isStarted()) {
                scheduler.start();
            }
            task.setSchedulerType(schedulerName);
            task.setQuartzSchedule(scheduler, jobKey);
            task.setTaskStatus(TaskStatus.Started);
        } catch (SchedulerException e) {
            throw new TaskException("任务调度失败: " + task.getTaskId(), e);
        }
    }

    public void startAll() {
        schedulers.values().forEach(s -> {
            try {
                if (!s.isStarted()) {
                    s.start();
                }
            } catch (SchedulerException e) {
                log.error("启动调度器失败 {}", s, e);
            }
        });
    }

    public void shutdownAll() {
        schedulers.values().forEach(s -> {
            try {
                s.shutdown(true);
            } catch (SchedulerException e) {
                log.error("关闭调度器失败 {}", s, e);
            }
        });
        schedulers.clear();
    }

    // 先于 TaskExecutionLog 停止，避免关闭过程中仍有任务写入无法上报的记录
    @Override
    public int getPhase() {
        return Integer.MAX_VALUE - 1;
    }

    @Override
    public void start() {
        running = true;
        startAll();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void stop() {
        running = false;
        shutdownAll();
    }

    @Override
    public void stop(Runnable callback) {
        try {
            stop();
        } finally {
            callback.run();
        }
    }
}
