package com.guilu.serverClient.client;

import com.guilu.Constants.ClientConstant.Task;
import com.guilu.domain.dto.task.TaskIdRequest;
import com.guilu.domain.dto.task.TaskRegisterRequest;
import com.guilu.domain.dto.task.TaskRunRequest;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.vo.SpringScheduledTaskDfiVo;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.RequestException.ConnectionException;
import com.guilu.instance.InstanceManager;
import com.guilu.manager.TaskManager;
import com.guilu.serverClient.Web.WebClientResultInfo;
import com.guilu.serverClient.Web.WebDispatchClient;
import com.guilu.utils.BeanUtils;
import com.guilu.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.core.ParameterizedTypeReference;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Slf4j
@RequiredArgsConstructor
public class TaskClient {
    private static final ParameterizedTypeReference<TaskExecutionVo> RUN_RESPONSE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<Boolean> BOOLEAN_RESPONSE =
            ParameterizedTypeReference.forType(Boolean.class);
    private static final ParameterizedTypeReference<Set<String>> WAIT_TASK_RESPONSE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<List<SpringScheduledTaskDfiVo>> SCHEDULED_TASK_RESPONSE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<List<TaskExecutionLogRecord>> RECORD_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * 业务模块内置节点，日志记录 -> 调度中心发送器
     */
    private static final String RECORD_SERVICE = "TaskTpConfigApplication";

    private final InstanceManager instanceManager;
    private final WebDispatchClient webDispatchClient;
    private final TaskManager taskManager;

    public boolean registerTask(TaskRegisterRequest request, String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if (isCurrentInstance(service, instanceConfig)) {
            return taskManager.register(request);
        }
        List<ServiceInstance> instances = requireInstances(instanceManager.getInstance(service, instanceConfig), service);
        return webDispatchClient.validResult(
                webDispatchClient.postDispatch(instances, request, service, webDispatchClient.path(Task.REGISTERTASK)));
    }

    public List<TaskExecutionVo> runTask(String taskId, String instanceConfig, String service, Boolean test) {
        validInstanceConfig(instanceConfig);
        List<ServiceInstance> instances = requireInstances(instanceManager.getInstance(service, instanceConfig), service);
        List<CompletableFuture<WebClientResultInfo>> futures = webDispatchClient.postDispatch(
                instances, new TaskRunRequest(taskId, test), service, webDispatchClient.path(Task.RUN), RUN_RESPONSE);
        List<TaskExecutionVo> res = new ArrayList<>(futures.size());
        for (CompletableFuture<WebClientResultInfo> future : futures) {
            try {
                WebClientResultInfo info = future.get();
                if (info.isSuccess() && info.getResult() instanceof TaskExecutionVo executionVo) {
                    res.add(executionVo);
                } else if (!info.isSuccess()) {
                    res.add(TaskExecutionVo.builder().execution(info.getErrorMsg()).build());
                    log.error("任务执行请求失败: {}", info.getErrorMsg());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                res.add(TaskExecutionVo.builder().execution("任务解析失败" + e.getMessage()).build());
                log.error("数据解析错误", e);
            } catch (ExecutionException e) {
                res.add(TaskExecutionVo.builder().execution("任务解析失败" + e.getMessage()).build());
                log.error("数据解析错误", e);
            }
        }
        return res;
    }

    public Boolean removeMFTaskByName(String taskId, String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if (isCurrentInstance(service, instanceConfig)) {
            return taskManager.removeMFTaskByName(taskId);
        }
        List<ServiceInstance> instances = requireInstances(instanceManager.getInstance(service, instanceConfig), service);
        List<CompletableFuture<WebClientResultInfo>> futures = webDispatchClient.postDispatch(
                instances, new TaskIdRequest(taskId), service, webDispatchClient.path(Task.CANCEL), BOOLEAN_RESPONSE);
        for (CompletableFuture<WebClientResultInfo> future : futures) {
            try {
                if (!future.get().isSuccess()) {
                    return false;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("数据解析错误", e);
                return false;
            } catch (ExecutionException e) {
                log.error("数据解析错误", e);
                return false;
            }
        }
        return true;
    }

    public List<String> getWaitTask(String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if (isCurrentInstance(service, instanceConfig)) {
            return taskManager.getWaitTask().stream().map(com.guilu.domain.Task::getTaskId).toList();
        }
        List<ServiceInstance> instances = requireInstances(instanceManager.getInstance(service, instanceConfig), service);
        List<CompletableFuture<WebClientResultInfo>> futures = webDispatchClient.postDispatch(
                instances, null, service, webDispatchClient.path(Task.GETWAITTASK), WAIT_TASK_RESPONSE);
        List<String> result = new ArrayList<>();
        for (CompletableFuture<WebClientResultInfo> future : futures) {
            try {
                Object value = future.get().getResult();
                if (value instanceof List<?> list) {
                    result.addAll(BeanUtils.copyList(list,String.class));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            } catch (ExecutionException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public List<SpringScheduledTaskDfiVo> getScheduleTasks(String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if (isCurrentInstance(service, instanceConfig)) {
            return taskManager.getScheduleTasks().values().stream().map(value -> {
                SpringScheduledTaskDfiVo vo = new SpringScheduledTaskDfiVo();
                vo.setCancel(value.getCancel());
                vo.setScheduledTaskName(value.getTaskId());
                return vo;
            }).toList();
        }
        List<ServiceInstance> instances = requireInstances(instanceManager.getInstance(service, instanceConfig), service);
        List<CompletableFuture<WebClientResultInfo>> futures = webDispatchClient.postDispatch(
                instances, null, service, webDispatchClient.path(Task.GETSCHEDULEDTASK), SCHEDULED_TASK_RESPONSE);
        List<SpringScheduledTaskDfiVo> result = new ArrayList<>(futures.size());
        for (CompletableFuture<WebClientResultInfo> future : futures) {
            try {
                Object value = future.get().getResult();
                if (value instanceof List<?> list) {
                    list.forEach(item -> result.add((SpringScheduledTaskDfiVo) item));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("数据解析错误", e);
            } catch (ExecutionException e) {
                log.error("数据解析错误", e);
            }
        }
        return result;
    }

    public List<TaskExecutionLogRecord> getRecord(String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        List<ServiceInstance> instances = requireInstances(instanceManager.getInstance(service, instanceConfig), service);
        List<CompletableFuture<WebClientResultInfo>> futures = webDispatchClient.postDispatch(
                instances, null, service, webDispatchClient.path(Task.GETLOGRECORD), RECORD_RESPONSE);
        List<TaskExecutionLogRecord> records = new ArrayList<>();
        for (CompletableFuture<WebClientResultInfo> future : futures) {
            try {
                Object value = future.get().getResult();
                if (value instanceof List<?> list) {
                    list.forEach(item -> records.add((TaskExecutionLogRecord) item));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("数据解析错误", e);
            } catch (ExecutionException e) {
                log.error("数据解析错误", e);
            }
        }
        return records;
    }

    /**
     * 任务执行记录发送器。
     */
    public boolean recordTaskExecution(List<TaskExecutionLogRecord> records) {
        if (Objects.equals(instanceManager.getCurAppName(), RECORD_SERVICE)) {
            // 调度中心自身直接返回 false 落盘，避免自己请求自己
            return false;
        }
        List<ServiceInstance> instances = instanceManager.getInstance(RECORD_SERVICE);
        if (instances.isEmpty()) {
            throw new ConnectionException("任务调度中心记录节点已全部关闭，记录将丢失");
        }
        String body = JsonUtils.parse(records).toJSONString(0);
        for (ServiceInstance serviceInstance : instances) {
            WebClientResultInfo info = webDispatchClient.postDispatch(
                    serviceInstance, body, RECORD_SERVICE,
                    webDispatchClient.path(Task.RECORDTASK), BOOLEAN_RESPONSE);
            if (webDispatchClient.validResult(info)) {
                return true;
            }
        }
        throw new ConnectionException("未找到可用记录节点");
    }

    private List<ServiceInstance> requireInstances(List<ServiceInstance> instances, String service) {
        if (instances == null || instances.isEmpty()) {
            throw new ConnectionException("未找到可用的服务实例: " + service);
        }
        return instances;
    }

    private boolean isCurrentInstance(String service, String instanceConfig) {
        if (!Objects.equals(instanceManager.getCurAppName(), service)) {
            return false;
        }
        if (instanceConfig == null || instanceConfig.isBlank()) {
            return true;
        }
        return Objects.equals(instanceManager.getCurInstanceConfig(), instanceConfig);
    }

    /**
     * @param instanceConfig 实例配置
     */
    private void validInstanceConfig(String instanceConfig) {
        if (!webDispatchClient.validInstanceConfig(instanceConfig)) {
            throw new BadDataException("InstanceConfig格式错误，要求:service@ip:port");
        }
    }
}
