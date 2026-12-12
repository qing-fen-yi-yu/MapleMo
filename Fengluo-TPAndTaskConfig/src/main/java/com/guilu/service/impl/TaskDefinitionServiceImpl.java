package com.guilu.service.impl;

import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.dto.task.TaskRegisterRequest;
import com.guilu.domain.po.TaskDefinition;
import com.guilu.domain.vo.SpringScheduledTaskDfiVo;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.enums.TaskType;
import com.guilu.enums.TriggerType;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.mapper.TaskDefinitionMapper;
import com.guilu.serverClient.client.TaskClient;
import com.guilu.service.ITaskDefinitionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.service.ITaskGroupRelationService;
import com.guilu.service.ITaskGroupService;
import com.guilu.utils.ObjectUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import org.quartz.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.Serializable;
import java.util.*;

/**
 * <p>
 * 任务定义 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@Service
@RequiredArgsConstructor
public class TaskDefinitionServiceImpl extends ServiceImpl<TaskDefinitionMapper, TaskDefinition> implements ITaskDefinitionService {
    private final TaskClient taskClient;

    @Transactional
    @Override
    public void addTaskDefinition(TaskDefinition taskDefinition) {
        if(validTaskDefinitionData(taskDefinition)) {
            super.save(taskDefinition);
            boolean registry = taskClient.registerTask(toConvertTaskRegisterRequest(taskDefinition),
                    taskDefinition.getService(),taskDefinition.getInstanceConfig());
            if(!registry){
                throw new TaskException("任务注册失败");
            }
        }
    }
    @Override
    public List<TaskExecutionVo> runTask(Long id, String instanceConfig,String service, Boolean test) {
        return taskClient.runTask(getById(id).getTaskName(), instanceConfig,service, test);
    }
    @Override
    public List<String> getWaitTask(String service,String instanceConfig) {
        return taskClient.getWaitTask(service,instanceConfig);
    }

    @Override
    public List<SpringScheduledTaskDfiVo> getScheduledScanTask(String service,String instanceConfig) {
        return taskClient.getScheduleTasks(service,instanceConfig);
    }

    @Override
    public Boolean cancelTaskByName(String taskId, Boolean isRemove, String service, String instanceConfig) {
        return taskClient.cancelMFTaskByName(taskId,isRemove,service,instanceConfig);
    }

    @Transactional
    @Override
    public boolean removeById(Serializable id) {
        TaskDefinition byId = getById(id);
        if(byId == null){
            throw new TaskException("该线程池并不存在");
        }
        super.removeById(id);
        String taskName = byId.getTaskName();
        String service = byId.getService();
        String instanceConfig = byId.getInstanceConfig();
        Boolean b = taskClient.cancelMFTaskByName(taskName,true,service,instanceConfig);
        if(!b){
            throw new TaskException("任务取消失败");
        }
        return true;
    }


    private boolean validTaskDefinitionData(TaskDefinition taskDefinition){
        TaskType taskType = taskDefinition.getTaskType();
        String cronExpression = taskDefinition.getCronExpression();
        return ObjectUtils.isNotEmpty(taskType) && StringUtils.isNotBlank(cronExpression);
    }
    private DispatchMFTask toDispatchMfTask(TaskDefinition def) {
        TaskType taskType = def.getTaskType();
        if (taskType == null) {
            throw new TaskException("任务类型禁止为空");
        }
        return switch (taskType) {
            case BEAN -> beanDispatchMfTask(def);
        };
    }
    //进行Task的初步转换然后交给业务模块获取执行类与方法
    private DispatchMFTask beanDispatchMfTask(TaskDefinition def) {
        String handler = def.getHandler();
        int sep = handler == null ? -1 : handler.indexOf('#');
        if (sep <= 0 || sep == handler.length() - 1) {
            throw new TaskException("The handler format must be BeanName'#'Method");
        }
        String beanName = handler.substring(0, sep).trim();
        String cron = def.getCronExpression();
        if (!CronExpression.isValidExpression(cron)) {
            throw new TaskException("Cron 表达式不合法: " + cron);
        }
        String methodName = handler.substring(sep + 1).trim();
        DispatchMFTask task = new DispatchMFTask(
                beanName, null, String.valueOf(def.getTaskName()),
                null,def.getParamsJson(), cron, def.getSchedulerType(),def.getConcurrencyType());
        task.setTriggerType(TriggerType.CRON);
        task.setMethodName(methodName);
        return task;
    }
    //任务注册请求转换器
    private TaskRegisterRequest toConvertTaskRegisterRequest(DispatchMFTask dispatchMFTask){
        TaskRegisterRequest taskRegisterRequest = new TaskRegisterRequest();
        taskRegisterRequest.setTaskId(dispatchMFTask.getTaskId());
        taskRegisterRequest.setCron(dispatchMFTask.getCron());
        taskRegisterRequest.setHandler(dispatchMFTask.getBeanName()+"#"+dispatchMFTask.getMethodName());
        taskRegisterRequest.setSchedulerType(dispatchMFTask.getSchedulerType());
        taskRegisterRequest.setParamsJson(dispatchMFTask.getParamsJson());
        taskRegisterRequest.setConcurrencyType(dispatchMFTask.getConcurrencyType());
        return taskRegisterRequest;
    }
    private TaskRegisterRequest toConvertTaskRegisterRequest(TaskDefinition taskDefinition){
        TaskRegisterRequest taskRegisterRequest = new TaskRegisterRequest();
        taskRegisterRequest.setTaskId(taskDefinition.getTaskName());
        taskRegisterRequest.setCron(taskDefinition.getCronExpression());
        taskRegisterRequest.setHandler(taskDefinition.getHandler());
        taskRegisterRequest.setSchedulerType(taskDefinition.getSchedulerType());
        taskRegisterRequest.setParamsJson(taskDefinition.getParamsJson());
        taskRegisterRequest.setConcurrencyType(taskDefinition.getConcurrencyType());
        return taskRegisterRequest;
    }
}
