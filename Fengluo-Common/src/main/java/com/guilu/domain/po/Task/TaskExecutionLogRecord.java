package com.guilu.domain.po.Task;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskExecutionLogRecord {
    private long recordTime;
    private TaskExecutionRecord taskExecution;
}
