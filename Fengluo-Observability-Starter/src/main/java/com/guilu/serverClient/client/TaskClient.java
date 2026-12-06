package com.guilu.serverClient.client;

import com.guilu.TaskConfig.TaskLog.TaskExecutionLog;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.DispatchScheduledTask;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.RequestException.ConnectionException;
import com.guilu.manager.TaskManager;
import com.guilu.serverClient.Web.WebClientResultInfo;
import com.guilu.serverClient.Web.WebDispatchClient;
import com.guilu.instance.InstanceManager;
import com.guilu.utils.BeanUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import com.guilu.Constants.ClientConstant.Task;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Slf4j
@RequiredArgsConstructor
public class TaskClient {
    private final InstanceManager instanceManager;
    private final WebDispatchClient webDispatchClient;
    private final String prefix;
    private final TaskManager taskManager;
    private final TaskExecutionLog taskExecutionLog;

    public boolean registerTask(DispatchMFTask task,String service,String instanceConfig){
        validInstanceConfig(instanceConfig);
        if(service.equals(instanceManager.getCurAppName()) && instanceManager.getCurInstanceId().equals(instanceConfig)){
            return taskManager.toRegistry(task);
        }
        List<ServiceInstance> instance = instanceManager.getInstance(service,instanceConfig);
        return webDispatchClient.validResult(
                webDispatchClient.postDispatch(instance,task,service,prefix+Task.REGISTERTASK));
    }
    public List<TaskExecutionVo> runTask(String taskId, String instanceConfig, String service, Boolean test) {
        validInstanceConfig(instanceConfig);
        if(service.equals(instanceManager.getCurAppName()) && instanceManager.getCurInstanceId().equals(instanceConfig)){
            return List.of(taskManager.runMFTask(taskId,test));
        }
        List<ServiceInstance> instance = instanceManager.getInstance(service, instanceConfig);
        List<CompletableFuture<WebClientResultInfo>> completableFutures =
                webDispatchClient.postDispatch(instance, taskId, service, prefix + Task.RUN);
        List<TaskExecutionVo> res = new ArrayList<>(completableFutures.size());
        for (CompletableFuture<WebClientResultInfo> completableFuture : completableFutures) {
            try {
                if(completableFuture.get().getResult() instanceof TaskExecutionVo executionVo){
                    res.add(executionVo);
                }
            } catch (InterruptedException | ExecutionException e) {
                String errMsg = "任务解析失败"+e.getMessage();
                res.add(TaskExecutionVo.builder().execution(errMsg).build());
                log.error("数据解析错误", e);
            }
        }
        return res;
    }

    public Boolean removeMFTaskByName(String taskId, String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if(service.equals(instanceManager.getCurAppName()) && instanceManager.getCurInstanceId().equals(instanceConfig)){
            return taskManager.removeMFTaskByName(taskId);
        }
        List<ServiceInstance> instance = instanceManager.getInstance(service, instanceConfig);
        List<CompletableFuture<WebClientResultInfo>> completableFutures = webDispatchClient.postDispatch(instance, taskId, service, instanceConfig);
        for(int i = 0;i < instance.size();i++){
            try {
                if(!completableFutures.get(i).get().isSuccess()){
                    //如果发生任务的失败，则直接返回其他的由执行者决定，先不进行再次回调执行节点进行执行
                    return  false;
                }
            } catch (InterruptedException | ExecutionException e) {
                log.error("数据解析错误", e);
            }
        }
        return true;
    }
    public List<DispatchMFTask> getWaitTask(String service, String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if(service.equals(instanceManager.getCurAppName()) && instanceManager.getCurInstanceId().equals(instanceConfig)){
            return taskManager.getWaitTask();
        }
        List<ServiceInstance> instance = instanceManager.getInstance(service, instanceConfig);
        List<CompletableFuture<WebClientResultInfo>> completableFutures = webDispatchClient.postDispatch(instance, null, service, Task.GETWAITTASK);
        return completableFutures.stream().map(webRes -> {
            try {
                Object result = webRes.get().getResult();
                return BeanUtils.toBean(result, DispatchMFTask.class);
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException(e);
            }

        }).toList();
    }
    public List<DispatchScheduledTask> getScheduleTasks(String service,String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if(service.equals(instanceManager.getCurAppName()) && instanceManager.getCurInstanceId().equals(instanceConfig)){
            return new ArrayList<>(taskManager.getScheduleTasks().values());
        }
        List<ServiceInstance> instance = instanceManager.getInstance(service, instanceConfig);
        List<CompletableFuture<WebClientResultInfo>> completableFutures = webDispatchClient.postDispatch(instance, null, service, Task.GETSCHEDULEDTASK);
        List<DispatchScheduledTask> scheduledTasks = new ArrayList<>(completableFutures.size());
        for (CompletableFuture<WebClientResultInfo> completableFuture : completableFutures) {
            try {
                if(completableFuture.get().isSuccess()){
                    scheduledTasks.add(BeanUtils.toBean(completableFuture.get().getResult(),DispatchScheduledTask.class));
                } else {
                    scheduledTasks.add(null);
                }
            } catch (InterruptedException | ExecutionException e) {
                log.error("数据解析错误", e);
            }
        }
        return scheduledTasks;
    }
    public List<TaskExecutionLogRecord> getRecord(String service,String instanceConfig) {
        validInstanceConfig(instanceConfig);
        if(service.equals(instanceManager.getCurAppName()) && instanceManager.getCurInstanceId().equals(instanceConfig)){
            return new ArrayList<>(taskExecutionLog.getRecord().values());
        }
        List<ServiceInstance> instance = instanceManager.getInstance(service, instanceConfig);
        List<CompletableFuture<WebClientResultInfo>> completableFutures =
                webDispatchClient.postDispatch(instance, null, service, Task.GETLOGRECORD);

        List<TaskExecutionLogRecord> records = new ArrayList<>();
        for (CompletableFuture<WebClientResultInfo> completableFuture : completableFutures) {
            try {
                WebClientResultInfo webClientResultInfo = completableFuture.get();
                records.add(BeanUtils.toBean(webClientResultInfo.getResult(), TaskExecutionLogRecord.class));
            } catch (InterruptedException | ExecutionException e) {
                log.error("数据解析错误", e);
            }
        }
        return records;
    }


    /**
     * 业务模块内置节点，日志记录-》调度中心发送器
     */
    private final String RECORDSERVICE = "TaskTpConfigApplication";
    //任务执行记录发送器
    public boolean recordTaskExecution(List<TaskExecutionLogRecord> records){
        if(instanceManager.getCurAppName().equals(RECORDSERVICE)){
            //若本身就是TaskTpConfigApplication则直接返回false冲入磁盘，等到下次执行时再写入
            return false;
        }
        List<ServiceInstance> instance = instanceManager.getInstance(RECORDSERVICE);
        if(instance.isEmpty()){
            throw new ConnectionException("任务调度中心记录节点以全部关闭，记录将丢失");
        }
        for (ServiceInstance serviceInstance : instance) {
            boolean b = webDispatchClient.validResult(
                    webDispatchClient.postDispatch(serviceInstance, records, RECORDSERVICE, "/maple/taskExecution/addRecord"
                    ));
            if(b) {
                return true;
            }
        }
        throw new ConnectionException("未找到可用记录节点");
    }
    /**
     * @param instanceConfig -实例配置
     * @return 实例格式校验结果
     */
    private void validInstanceConfig(String instanceConfig){
        if(!webDispatchClient.validInstanceConfig(instanceConfig)){
            throw new BadDataException("InstanceConfig格式错误，要求:service@ip:port");
        }
    }
}
