package com.guilu.quartz;

import com.guilu.domain.DispatchMFTask;
import com.guilu.enums.ConcurrencyType;
import com.guilu.enums.TriggerType;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.quartz.Job.AbstractMfJob;
import com.guilu.quartz.Job.DiableConMfTaskJob;
import com.guilu.quartz.Job.MftaskJob;
import com.guilu.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;

import java.util.Map;

/**
 * Quartz 构建工具。
 * <p>
 * 这里只负责构建 JobDetail / Trigger
 * 调度器统一由 {@code MfSchedulerManager} 创建和管理。
 */
@Slf4j
public final class MfTaskUtils {

    private MfTaskUtils() {
    }

    public static JobDetail getJobDetail(DispatchMFTask task, JobDataMap jobDataMap) {
        Class<? extends AbstractMfJob> jobClass = getJobClass(task.getConcurrencyType());
        return JobBuilder.newJob(jobClass)
                .withIdentity(new JobKey(task.getTaskId(), task.getGroup()))
                .usingJobData(jobDataMap)
                .build();
    }

    public static JobDetail getJobDetail(DispatchMFTask task, Map<String, Object> map) {
        return getJobDetail(task, toJobDataMap(map));
    }

    /**
     * @param map - 任务中必须携带 mftask 参数并传入 DispatchMFTask 对象
     */
    public static JobDataMap toJobDataMap(Map<String, Object> map) {
        JobDataMap jobDataMap = new JobDataMap();
        jobDataMap.putAll(map);
        return jobDataMap;
    }

    /**
     * @param config      第一个参数为执行次数，第二个参数为执行间隔（秒）
     * @param triggerType 触发类型
     * @param jobKey      触发器绑定到哪个 Job，同时用于生成稳定的 TriggerKey
     */
    public static Trigger createTrigger(String[] config, TriggerType triggerType, JobKey jobKey) {
        if (triggerType == null) {
            throw new TaskException("任务触发类型不能为空");
        }
        if (jobKey == null) {
            throw new TaskException("任务 JobKey 不能为空");
        }
        if (config == null || config.length == 0 || StringUtils.isBlank(config[0])) {
            throw new TaskException("任务配置参数为空");
        }
        String triggerName = jobKey.getName() + "-" + triggerType.name().toLowerCase();
        if (triggerType == TriggerType.SIMPLE) {
            if (config.length < 2 || StringUtils.isBlank(config[1])) {
                throw new TaskException("任务配置参数为空");
            }
            SimpleScheduleBuilder simpleScheduleBuilder = SimpleScheduleBuilder.simpleSchedule()
                    .withMisfireHandlingInstructionFireNow()
                    .withRepeatCount(Integer.parseInt(config[0]))
                    .withIntervalInSeconds(Integer.parseInt(config[1]));
            return TriggerBuilder.newTrigger()
                    .withIdentity(triggerName, jobKey.getGroup())
                    .startNow()
                    .withSchedule(simpleScheduleBuilder)
                    .build();
        }
        CronScheduleBuilder cronScheduleBuilder = CronScheduleBuilder.cronSchedule(validToResetCron(config[0]));
        return TriggerBuilder.newTrigger()
                .withIdentity(triggerName, jobKey.getGroup())
                .startNow()
                .withSchedule(cronScheduleBuilder)
                .build();
    }

    private static Class<? extends AbstractMfJob> getJobClass(ConcurrencyType concurrencyType) {
        if (concurrencyType == null) {
            return MftaskJob.class;
        }
        switch (concurrencyType) {
            case ENEBLE ->  {
                return MftaskJob.class;
            }
            case DISABLE ->   {
                return DiableConMfTaskJob.class;
            }
        }
        throw new BadDataException("并发策略不存在");
    }
    private static String validToResetCron(String cron){
        String[] parts = cron.trim().split("\\s+");
        if (parts.length == 5) {
            String dow = "*".equals(parts[4]) ? "?" : parts[4];
            return "0 " + parts[0] + " " + parts[1] + " " + parts[2]
                    + " " + parts[3] + " " + dow;
        }
        return cron;
    }
}
