package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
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

    /**
     * 兼容 Jackson 以数字（@JsonValue 输出）或枚举名称反序列化。
     */
    @JsonCreator
    public static TaskExecutionStatus from(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        for (TaskExecutionStatus status : values()) {
            if (status.name().equalsIgnoreCase(text) || String.valueOf(status.status).equals(text)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知任务执行状态: " + value);
    }
}
