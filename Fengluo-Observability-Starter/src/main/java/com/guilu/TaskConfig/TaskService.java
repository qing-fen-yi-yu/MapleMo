package com.guilu.TaskConfig;

import cn.hutool.core.convert.Convert;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONException;
import com.guilu.TaskConfig.TaskLog.TaskExecutionLog;
import com.guilu.annotation.MFTask;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.Task;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.vo.SpringScheduledTaskDfiVo;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.enums.TaskStatus;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.manager.MfSchedulerManager;
import com.guilu.manager.TaskManager;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import org.quartz.*;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class TaskService {
    private final TaskManager taskManager;
    private final TaskExecutionLog taskExecutionLog;
    private final MfSchedulerManager schedulerManager;
    private final ConfigurableListableBeanFactory beanFactory;

    public TaskExecutionVo runTask(String id, Boolean test) {
        //返回任务的执行信息
        DispatchMFTask mfTask = taskManager.getMFTaskByName(id);
        if(mfTask == null) {
            throw new TaskException("不存在该任务");
        }
        long now = System.currentTimeMillis();
        if(!test){
            runTask(mfTask);
        } else {
            //测试任务-只运行一次
            return testTask(mfTask);
        }
        return taskExecutionLog.getTaskExecution(mfTask.getTaskId(),now);
    }

    public boolean removeByTaskId(String taskId) {
        boolean b = taskManager.removeMFTaskByName(taskId);
        if(!b){
            throw new TaskException("任务取消失败");
        }
        return true;
    }

    public void runTask(DispatchMFTask mfTask){
        try {
            if(schedulerCondition(mfTask)){
                Scheduler scheduler = mfTask.getScheduler();
                if(scheduler != null){
                    scheduler.start();
                } else {
                    Map<String, Scheduler> stringSchedulerMap = schedulerManager.get(mfTask.getSchedulerType());
                    scheduler = schedulerManager.getSchedulerByMap(stringSchedulerMap);
                    mfTask.setSchedulerType(schedulerManager.getSchedulerNameByMap(stringSchedulerMap));
                    mfTask.setQuartzSchedule(scheduler, new JobKey(mfTask.getTaskId(), mfTask.getGroup()));
                    mfTask.setTaskStatus(TaskStatus.Started);
                    scheduler.start();
                }
            }
        } catch (SchedulerException e) {
            throw new RuntimeException(e);
        }
    }
    public TaskExecutionVo testTask(DispatchMFTask mfTask){
        return taskManager.testTask(mfTask);
    }
    private boolean schedulerCondition(DispatchMFTask mfTask) {
        //判断能否进行使用调度器
        try {
            Scheduler scheduler = mfTask.getScheduler();
            if (scheduler == null) {
                return true;
            } else {
                return !scheduler.isStarted();
            }
        } catch (SchedulerException e) {
            throw new RuntimeException(e);
        }
    }
    public boolean addTask(DispatchMFTask mfTask) {
        completeDispatchMfTask(mfTask); //对mftask信息进行完善补充
        return taskManager.toRegistry(mfTask);
    }
    public Set<String> getWaitTask() {
        return taskManager.getWaitTask().stream().map(Task::getTaskId).collect(Collectors.toSet());
    }
    public List<SpringScheduledTaskDfiVo> getScheduledTask() {
        return taskManager.getScheduleTasks().values().stream().map(value -> {
            SpringScheduledTaskDfiVo springScheduledTaskDfiVo = new SpringScheduledTaskDfiVo();
            springScheduledTaskDfiVo.setCancel(value.getCancel());
            springScheduledTaskDfiVo.setScheduledTaskName(value.getTaskId());
            return springScheduledTaskDfiVo;
        }).toList();
    }
    public List<TaskExecutionLogRecord> getScheduledLogRecord(){
        return taskExecutionLog.getRecord().values().stream().toList();
    }

    public void completeDispatchMfTask(DispatchMFTask dispatchMFTask){
        String methodName = dispatchMFTask.getMethodName();
        String beanName = dispatchMFTask.getBeanName();
        Object bean;
        try {
            bean = beanFactory.getBean(beanName);
        } catch (NoSuchBeanDefinitionException e) {
            throw new TaskException("无法获取执行Bean: " + beanName, e);
        }

        // 代理对象上拿不到方法注解，回到目标类上查找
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
        dispatchMFTask.setArgs(parseArgs(dispatchMFTask.getParamsJson(),target));
    }
    private Object[] parseArgs(String paramsJson, Method method) {
        Class<?>[] types = method.getParameterTypes();
        JSONArray array;
        try {
            array = StringUtils.isBlank(paramsJson) ? new JSONArray() : JsonUtils.parseArray(paramsJson);
        } catch (JSONException e) {
            throw new TaskException("任务参数不是合法的 JSON 数组", e);
        }
        if (array.size() != types.length) {
            throw new TaskException("任务参数个数不匹配: 方法需要 " + types.length + " 个, 实际 " + array.size() + " 个");
        }
        Object[] args = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            args[i] = Convert.convert(types[i], array.get(i));
        }
        return args;
    }
}
