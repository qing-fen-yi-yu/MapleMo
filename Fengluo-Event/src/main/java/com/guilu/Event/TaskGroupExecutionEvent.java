package com.guilu.Event;

import com.guilu.enums.TaskExecutionStatus;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 任务组整体执行结束事件。
 * <p>
 * TaskDispatch 发布该事件，由日志模块监听并落库，避免调度模块依赖具体的日志实现。
 */
@Getter
public class TaskGroupExecutionEvent {
    private final Long groupId;
    private final String handler;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final TaskExecutionStatus status;
    private final Throwable error;
    private final String durationRes;

    public TaskGroupExecutionEvent(Long groupId, String handler, LocalDateTime start, LocalDateTime end,
                                   TaskExecutionStatus status, Throwable error, String durationRes) {
        this.groupId = groupId;
        this.handler = handler;
        this.start = start;
        this.end = end;
        this.status = status;
        this.error = error;
        this.durationRes = durationRes;
    }
}
