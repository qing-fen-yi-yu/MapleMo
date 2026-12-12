package com.guilu.manager;

import cn.hutool.core.convert.Convert;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONException;
import com.guilu.annotation.MFTask;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.DispatchScheduledTask;
import com.guilu.domain.Task;
import com.guilu.domain.dto.task.TaskRegisterRequest;
import com.guilu.domain.task.TaskGroupContext;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.enums.ConcurrencyType;
import com.guilu.enums.TaskExecutionStatus;
import com.guilu.enums.TriggerType;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.quartz.MfTaskUtils;
import com.guilu.quartz.constants.DataKey;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.ObjectUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RequiredArgsConstructor
public class TaskManager {
    private final MfSchedulerManager mfSchedulerManager;
    private final ConfigurableListableBeanFactory beanFactory;
    private final Map<String, DispatchScheduledTask> scheduleTasks = new ConcurrentHashMap<>();
    private final Map<String, DispatchMFTask> mfTasks = new ConcurrentHashMap<>();
    //取消任务队列
    private final Map<String, Task> cancelTasks = new ConcurrentHashMap<>();

    public Map<String, DispatchMFTask> getMfTasks() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(mfTasks));
    }

    public Map<String, DispatchScheduledTask> getScheduleTasks() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(scheduleTasks));
    }

    public DispatchMFTask getMFTaskByName(String name) {
        return mfTasks.get(name);
    }

    public DispatchScheduledTask getScheduledTaskByName(String name) {
        return scheduleTasks.get(name);
    }

    public Map<String, Task> getCancelTasks() {
        return Collections.unmodifiableMap(cancelTasks);
    }

    public Task getCancelTask(String taskId) {
        return cancelTasks.get(taskId);
    }

    public boolean toRegistry(Task task) {
        if (task == null) {
            return false;
        }
        try {
            if (task instanceof DispatchMFTask dispatchMfTask) {
                return !scheduleTasks.containsKey(task.getTaskId())
                        && mfTasks.putIfAbsent(task.getTaskId(), dispatchMfTask) == null;
            } else if (task instanceof DispatchScheduledTask dispatchScheduledTask) {
                return !mfTasks.containsKey(task.getTaskId())
                        && scheduleTasks.putIfAbsent(task.getTaskId(), dispatchScheduledTask) == null;
            }
        } catch (Exception e) {
            log.error("注册任务失败", e);
            return false;
        }
        log.warn("该任务类型暂不支持");
        return false;
    }

    /**
     * 远程调度中心下发的注册请求：在执行节点本地解析 Bean、方法与参数后登记。
     */
    public boolean register(TaskRegisterRequest request) {
        if (request == null || StringUtils.isBlank(request.getTaskId())) {
            throw new TaskException("任务 ID 不能为空");
        }
        if (StringUtils.isBlank(request.getHandler())) {
            throw new TaskException("任务处理器不能为空");
        }
        int sep = request.getHandler().indexOf('#');
        if (sep <= 0 || sep == request.getHandler().length() - 1) {
            throw new TaskException("任务处理器格式必须为 beanName#methodName");
        }
        String beanName = request.getHandler().substring(0, sep).trim();
        String methodName = request.getHandler().substring(sep + 1).trim();

        Object bean;
        try {
            bean = beanFactory.getBean(beanName);
        } catch (NoSuchBeanDefinitionException e) {
            throw new TaskException("无法获取执行 Bean: " + beanName, e);
        }
        Method method = findMfTaskMethod(bean, methodName);
        Object[] args = parseArgs(request.getParamsJson(), method);

        DispatchMFTask task = new DispatchMFTask(beanName, method, request.getTaskId(), args,
                request.getParamsJson(), request.getCron(), request.getSchedulerType(),
                request.getConcurrencyType() == null ? ConcurrencyType.ENEBLE : request.getConcurrencyType());
        task.setMethodName(methodName);
        task.setTarget(bean);
        task.setTriggerType(TriggerType.CRON);
        return toRegistry(task);
    }

    private Method findMfTaskMethod(Object bean, String methodName) {
        Method target = null;
        for (Method m : AopUtils.getTargetClass(bean).getMethods()) {
            if (m.getName().equals(methodName) && m.isAnnotationPresent(MFTask.class)) {
                if (target != null) {
                    throw new TaskException("存在多个同名的 @MFTask 方法: " + methodName);
                }
                target = m;
            }
        }
        if (target == null) {
            throw new TaskException("不存在该执行方法: " + methodName);
        }
        return target;
    }

    private Object[] parseArgs(String paramsJson, Method method) {
        Class<?>[] types = method.getParameterTypes();
        boolean hasContext = false;
        for (int i = 0; i < types.length; i++) {
            if (types[i] == TaskGroupContext.class) {
                if (i != types.length - 1) {
                    throw new TaskException("TaskGroupContext 必须是方法的最后一个参数: " + method.getName());
                }
                hasContext = true;
            }
        }
        int expected = hasContext ? types.length - 1 : types.length;
        JSONArray array;
        try {
            array = StringUtils.isBlank(paramsJson) ? new JSONArray() : JsonUtils.parseArray(paramsJson);
        } catch (JSONException e) {
            throw new TaskException("任务参数不是合法的 JSON 数组", e);
        }
        if (array.size() != expected) {
            throw new TaskException("任务参数个数不匹配: 方法需要 " + expected + " 个, 实际 " + array.size() + " 个");
        }
        Object[] args = new Object[expected];
        for (int i = 0; i < expected; i++) {
            args[i] = Convert.convert(types[i], array.get(i));
        }
        return args;
    }

    /**
     * 将任务交给 Quartz。调度器创建、启动、重复调度幂等处理都在 MfSchedulerManager 内完成。
     */
    public void schedule(DispatchMFTask task) {
        if (task == null) {
            throw new TaskException("任务不存在");
        }
        if (StringUtils.isBlank(task.getCron())) {
            throw new TaskException("任务 Cron 表达式为空: " + task.getTaskId());
        }
        if (task.getTriggerType() == null) {
            task.setTriggerType(TriggerType.CRON);
        }
        JobDetail job = MfTaskUtils.getJobDetail(task, Map.of(DataKey.MFTASK, task));
        Trigger trigger = MfTaskUtils.createTrigger(new String[]{task.getCron()}, TriggerType.CRON, job.getKey());
        mfSchedulerManager.schedule(task, job, trigger);
    }

    /**
     * 立即触发一次任务，用于任务组执行。不依赖 cron 表达式。
     */
    public void scheduleOnce(DispatchMFTask task) {
        if (task == null) {
            throw new TaskException("任务不存在");
        }
        task.setTriggerType(TriggerType.SIMPLE);
        JobDetail job = MfTaskUtils.getJobDetail(task, Map.of(DataKey.MFTASK, task));
        Trigger trigger = MfTaskUtils.createTrigger(new String[]{"0", "1"}, TriggerType.SIMPLE, job.getKey());
        // 重新执行同一任务组时，先清理可能残留的同名 Job，确保使用本次运行的克隆数据
        try {
            Scheduler scheduler = mfSchedulerManager.get(task.getSchedulerType()).scheduler();
            JobKey jobKey = job.getKey();
            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey);
            }
            if (scheduler.checkExists(trigger.getKey())) {
                scheduler.unscheduleJob(trigger.getKey());
            }
        } catch (Exception e) {
            throw new TaskException("清理旧任务失败: " + task.getTaskId(), e);
        }
        mfSchedulerManager.schedule(task, job, trigger);
    }

    /**
     * 中断正在执行的任务。
     * 仅当 Job 实现 {@code InterruptableJob} 时生效，且业务方法需要配合响应中断。
     */
    public boolean interrupt(DispatchMFTask task) {
        if (task == null) {
            return false;
        }
        Scheduler scheduler = task.getScheduler();
        JobKey jobKey = task.getJobKey();
        if (scheduler == null || jobKey == null) {
            return false;
        }
        try {
            return scheduler.interrupt(jobKey);
        } catch (Exception e) {
            log.warn("中断任务失败: taskId={}", task.getTaskId(), e);
            return false;
        }
    }

    /**
     * 直接取消指定任务实例，不查全局注册表。用于任务组克隆任务。
     */
    public boolean cancelTask(DispatchMFTask task) {
        if (task == null) {
            return false;
        }
        return cancelMfTask(task);
    }

    public boolean removeScheduledTaskByName(String taskId) {
        DispatchScheduledTask task = getScheduledTaskByName(taskId);
        if (task == null) {
            return false;
        }
        try {
            boolean cancel = task.cancel();
            if (!cancel) {
                log.warn("Schedule cancel error: taskId={}", taskId);
                return false;
            }
            boolean removed = scheduleTasks.remove(taskId, task);
            cancelTasks.put(taskId, task);
            return true;
        } catch (Exception e) {
            log.error("取消任务失败: taskId={}", taskId, e);
            return false;
        }
    }

    public boolean removeMFTaskByName(String taskId) {
        DispatchMFTask mfTask = getMFTaskByName(taskId);
        if (mfTask == null) {
            log.warn("mftask not found: taskId={}", taskId);
            return false;
        }
        try {
            // 尚未进入调度器的任务没有 Job 可取消，直接从注册表移除即可
            boolean cancel = cancelMfTask(mfTask);
            if (cancel) {
                mfTasks.remove(taskId, mfTask);
                cancelTasks.put(taskId, mfTask);
                return true;
            }
            log.warn("mftask cancel error: taskId={}", taskId);
        } catch (Exception e) {
            log.error("取消任务失败", e);
        }
        return false;
    }
    public boolean cancelMfTaskByTaskId(String taskId){
        DispatchMFTask mfTask = getMFTaskByName(taskId);
        if(mfTask == null) {
            log.warn("不存在该任务");
            return false;
        }
        return cancelMfTask(mfTask);
    }
    private boolean cancelMfTask(DispatchMFTask mfTask){
        return mfTask.getScheduler() == null || mfTask.cancel();
    }

    public TaskExecutionVo testTask(String taskId) {
        return testTask(mfTasks.get(taskId));
    }

    /**
     * 执行一次并返回原始返回值，供任务组向下游传递前置结果。
     */
    public InvokeResult invokeOnce(DispatchMFTask task) {
        if (task == null) {
            throw new BadDataException("定义的 task 不存在");
        }
        try {
            Object bean = beanFactory.getBean(task.getBeanName());
            if (ObjectUtils.isEmpty(bean)) {
                // 任务组克隆任务不能影响原任务的注册信息
                if (!task.isGroupTask()) {
                    mfTasks.remove(task.getTaskId());
                    log.warn("已移除{}无效任务", task.getTaskId());
                }
                throw new TaskException("执行类Bean不存在: " + task.getBeanName());
            }
            return new InvokeResult(task.testTask(bean), null);
        } catch (Throwable e) {
            log.error("{}任务执行异常", task.getTaskId(), e);
            return new InvokeResult(null, e);
        }
    }

    public TaskExecutionVo testTask(DispatchMFTask task) {
        if (task == null) {
            throw new BadDataException("定义的 task 不存在");
        }
        InvokeResult result = invokeOnce(task);
        if (result.error() == null) {
            return TaskExecutionVo.builder()
                    .runRes(toJson(result.result()))
                    .taskExecutionStatus(TaskExecutionStatus.SUCCESS)
                    .build();
        }
        return TaskExecutionVo.builder()
                .runRes(toJson(result.result()))
                .taskExecutionStatus(TaskExecutionStatus.ERROR)
                .execution(result.error().getMessage())
                .build();
    }

    public record InvokeResult(Object result, Throwable error) {
    }

    private static String toJson(Object value) {
        if (value == null) {
            return "";
        }
        try {
            return JsonUtils.parse(value).toJSONString(0);
        } catch (Exception e) {
            // 普通字符串返回值不是合法 JSON，直接转字符串即可
            return String.valueOf(value);
        }
    }

    public List<DispatchMFTask> getWaitTask() {
        List<DispatchMFTask> result = new ArrayList<>();
        for (DispatchMFTask task : mfTasks.values()) {
            try {
                Scheduler scheduler = task.getScheduler();
                if (scheduler == null || !scheduler.isStarted()) {
                    result.add(task);
                }
            } catch (Exception e) {
                log.warn("获取等待任务状态失败: taskId={}", task.getTaskId(), e);
            }
        }
        return result;
    }
}
