package com.guilu.TaskConfig;

import com.guilu.TaskConfig.TaskLog.TaskExecutionLog;
import com.guilu.domain.DispatchMFTask;
import com.guilu.domain.Task;
import com.guilu.domain.dto.task.TaskRegisterRequest;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.vo.SpringScheduledTaskDfiVo;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.manager.TaskManager;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class TaskService {
    private final TaskManager taskManager;
    private final TaskExecutionLog taskExecutionLog;

    public TaskExecutionVo runTask(String id, Boolean test) {
        DispatchMFTask mfTask = taskManager.getMFTaskByName(id);
        if (mfTask == null) {
            throw new TaskException("不存在该任务: " + id);
        }
        if (Boolean.TRUE.equals(test)) {
            // 测试任务-只运行一次
            return taskManager.testTask(mfTask);
        }
        long now = System.currentTimeMillis();
        taskManager.schedule(mfTask);
        return taskExecutionLog.getTaskExecution(mfTask.getTaskId(), now);
    }

    public boolean removeByTaskId(String taskId) {
        boolean b = taskManager.removeMFTaskByName(taskId);
        if (!b) {
            throw new TaskException("任务取消失败");
        }
        return true;
    }

    public TaskExecutionVo testTask(DispatchMFTask mfTask) {
        return taskManager.testTask(mfTask);
    }

    public boolean addTask(TaskRegisterRequest request) {
        return taskManager.register(request);
    }

    public List<String> getWaitTask() {
        return taskManager.getWaitTask().stream().map(Task::getTaskId).toList();
    }
    public List<SpringScheduledTaskDfiVo> getScheduledTask() {
        return taskManager.getScheduleTasks().values().stream().map(value -> {
            SpringScheduledTaskDfiVo springScheduledTaskDfiVo = new SpringScheduledTaskDfiVo();
            springScheduledTaskDfiVo.setCancel(value.getCancel());
            springScheduledTaskDfiVo.setScheduledTaskName(value.getTaskId());
            return springScheduledTaskDfiVo;
        }).toList();
    }

    public List<TaskExecutionLogRecord> getScheduledLogRecord() {
        return taskExecutionLog.getRecord().values().stream().toList();
    }
}
