package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.guilu.domain.po.Task.TaskExecutionRecord;
import com.guilu.domain.vo.TaskExecutionVo;
import lombok.Getter;

import java.util.function.Function;

@Getter
public enum TaskExecutionStatus {
    SUCCESS(0, taskExecutionRecord -> TaskExecutionVo.builder()
                    .runRes(taskExecutionRecord.getDurationRes())
                    .taskExecutionStatus(taskExecutionRecord.getStatus())
                    .build()),
    ERROR(1,taskExecutionRecord -> TaskExecutionVo.builder()
            .runRes(taskExecutionRecord.getDurationRes())
            .execution(taskExecutionRecord.getErrorMessage())
            .build()),
    TIMEOUT(3, taskExecutionRecord -> TaskExecutionVo.builder()
            .runRes(taskExecutionRecord.getDurationRes())
            .execution("task run timout")
            .taskExecutionStatus(taskExecutionRecord.getStatus())
            .build());
    @EnumValue
    @JsonValue
    private final Integer status;
    private final Function<TaskExecutionRecord,TaskExecutionVo> toRes;
    TaskExecutionStatus(Integer status, Function<TaskExecutionRecord, TaskExecutionVo> mapper) {
        this.status = status;
        this.toRes = mapper;
    }

}
