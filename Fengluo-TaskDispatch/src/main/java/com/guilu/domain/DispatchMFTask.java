package com.guilu.domain;

import com.guilu.Event.TaskExecutionEvent;
import com.guilu.EventPublisher.AbstractEventPublisher;
import com.guilu.domain.task.TaskGroupContext;
import com.guilu.enums.ConcurrencyType;
import com.guilu.enums.TriggerType;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.quartz.constants.GroupName;
import com.guilu.utils.StringUtils;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.aop.support.AopUtils;
import org.springframework.lang.Nullable;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;

@Slf4j
public class DispatchMFTask extends Task {
    @Getter
    private final String beanName;
    @Getter
    @Setter
    private Object[] args;
    @Getter
    private final String paramsJson;   // 调度中心透传的原始 JSON，不参与解析
    @Getter
    @Setter
    private String schedulerType;
    @Nullable
    @Getter
    private volatile Scheduler scheduler; // Quartz调度器
    @Nullable
    @Getter
    private volatile JobKey jobKey;
    @Getter
    @Setter
    private volatile String group;
    @Setter
    @Getter
    private TriggerType triggerType;
    @Setter
    @Getter
    private String cron;
    @Setter
    @Getter
    private String methodName;
    @Getter
    @Setter
    private Object target;
    @Setter
    @Getter
    private ConcurrencyType concurrencyType;
    /** 是否为任务组执行创建的克隆任务 */
    @Getter
    @Setter
    private boolean groupTask;
    /** 所属任务组 ID，仅任务组克隆任务使用 */
    @Getter
    @Setter
    private Long groupId;
    /** 本次任务组运行的唯一标识，用于隔离同一 groupId 的多次运行 */
    @Getter
    @Setter
    private String groupRunId;
    /** 任务组执行上下文，任务方法声明 TaskGroupContext 参数时注入 */
    @Getter
    @Setter
    private TaskGroupContext context;

    public DispatchMFTask(String beanName, Method method, String taskId,
                          Object[] args, String paramsJson, String cron,
                          String schedulerType,ConcurrencyType concurrencyType) {
        super(taskId, method);
        this.beanName = beanName;
        this.args = args == null ? new Object[0] : args.clone();
        this.paramsJson = paramsJson;
        this.group = GroupName.DEFAULT;
        this.jobKey = new JobKey(taskId, GroupName.DEFAULT);
        this.cron = cron;
        this.schedulerType = StringUtils.isBlank(schedulerType) ? "DEFAULT" : schedulerType;
        this.concurrencyType = concurrencyType;
    }

    /**
     * 为任务组执行创建独立克隆。
     * <p>
     * 克隆任务不进入全局注册表，Quartz 分组使用 {@code GROUP:<groupId>}，
     * 与原任务以及其它任务组互不影响。
     */
    public DispatchMFTask copyForGroup(Long groupId, String groupRunId) {
        DispatchMFTask copy = new DispatchMFTask(beanName, getMethod(), getTaskId(), args,
                paramsJson, cron, schedulerType, concurrencyType);
        copy.setMethodName(methodName);
        copy.setTarget(target);
        copy.setTriggerType(triggerType);
        copy.setGroupTask(true);
        copy.setGroupId(groupId);
        copy.setGroupRunId(groupRunId);
        copy.setGroup("GROUP:" + groupId);
        return copy;
    }

    /**
     * 构建最终调用参数。
     * 任务方法最后一个参数声明为 {@link TaskGroupContext} 时自动追加，
     * 单任务执行使用空上下文。
     */
    public Object[] buildArgs() {
        Object[] base = getArgs();
        Method method = getMethod();
        if (method == null) {
            return base.clone();
        }
        Class<?>[] types = method.getParameterTypes();
        if (types.length == base.length) {
            return base.clone();
        }
        if (types.length == base.length + 1 && types[types.length - 1] == TaskGroupContext.class) {
            Object[] full = Arrays.copyOf(base, types.length);
            full[types.length - 1] = context == null ? TaskGroupContext.empty() : context;
            return full;
        }
        return base.clone();
    }

    /**
     * 只执行一次，用于验证任务配置。业务异常原样抛出，避免把失败误报为成功。
     */
    public Object testTask(Object bean) {
        if (bean == null) {
            throw new TaskException("任务执行 Bean 不存在: " + getTaskId());
        }
        if (getMethod() == null) {
            throw new TaskException("任务执行方法未解析: " + getTaskId());
        }
        try {
            Method invocable = AopUtils.selectInvocableMethod(getMethod(), bean.getClass());
            ReflectionUtils.makeAccessible(invocable);
            return invocable.invoke(bean, buildArgs());
        } catch (InvocationTargetException e) {
            Throwable target = e.getTargetException();
            throw new TaskException("任务执行异常: " + getTaskId(), target);
        } catch (IllegalAccessException e) {
            throw new TaskException("任务方法不可访问: " + getTaskId(), e);
        }
    }

    public void setQuartzSchedule(Scheduler scheduler, JobKey jobKey) {
        this.scheduler = scheduler;
        this.jobKey = jobKey;
    }

    public boolean cancel() {
        Scheduler scheduler1 = scheduler;
        if (scheduler1 == null || jobKey == null) {
            log.warn("任务取消失败,cause:任务调度器/jobkey为null, taskId={}", getTaskId());
            return false;
        }
        try {
            return scheduler1.deleteJob(jobKey);
        } catch (SchedulerException e) {
            log.error("取消 Quartz 任务失败 taskId={}", getTaskId(), e);
        }
        return false;
    }

    public void toWriteExecutionLog(DispatchMFTask task, Object handler, Method method, Object invokeRes,
                                    Throwable throwable, LocalDateTime start, LocalDateTime end) {
        try {
            AbstractEventPublisher.publishEvent(
                    new TaskExecutionEvent(this, task, handler, method.getName(), invokeRes, throwable, start, end));
        } catch (Exception e) {
            log.error("发布任务执行事件失败: taskId={}", task.getTaskId(), e);
        }
    }
}
