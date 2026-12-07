package com.guilu.domain.vo;

import com.guilu.enums.TaskExecutionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskExecutionVo {
    private TaskExecutionStatus taskExecutionStatus;
    private String runRes;
    private String execution;
}
