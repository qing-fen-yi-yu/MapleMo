package com.guilu.serverClient.RequestPoint;

import com.guilu.Constants.ClientConstant.Task;
import com.guilu.TaskConfig.TaskService;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.dto.task.TaskIdRequest;
import com.guilu.domain.dto.task.TaskRegisterRequest;
import com.guilu.domain.dto.task.TaskRunRequest;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.vo.SpringScheduledTaskDfiVo;
import com.guilu.domain.vo.TaskExecutionVo;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 任务接收节点，对当前服务中执行的任务进行执行。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "task.dispatch", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TaskClientRequestPoint {
    private final TaskService taskService;

    @PostMapping(Task.RUN)
    public TaskExecutionVo runTask(@RequestBody TaskRunRequest request, HttpServletRequest httpRequest) {
        return taskService.runTask(request.getTaskId(), request.getTest());
    }

    @PostMapping(Task.CANCEL)
    public boolean cancelTask(@RequestBody TaskIdRequest request, HttpServletRequest httpRequest) {
        return taskService.removeByTaskId(request.getTaskId());
    }

    @PostMapping(Task.REGISTERTASK)
    public boolean addTask(@RequestBody TaskRegisterRequest request, HttpServletRequest httpRequest) {
        log.trace("接收任务注册请求: {}", request);
        return taskService.addTask(request);
    }

    @PostMapping(Task.GETWAITTASK)
    public List<String> getWaitTask(HttpServletRequest httpRequest) {
        return taskService.getWaitTask();
    }

    @PostMapping(Task.GETSCHEDULEDTASK)
    public List<SpringScheduledTaskDfiVo> getScheduledTask(HttpServletRequest httpRequest) {
        return taskService.getScheduledTask();
    }

    @PostMapping(Task.GETLOGRECORD)
    public List<TaskExecutionLogRecord> getLogRecord(HttpServletRequest httpRequest) {
        return taskService.getScheduledLogRecord();
    }
}
