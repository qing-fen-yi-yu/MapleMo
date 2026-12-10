package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 任务组执行模式
 */
@Getter
public enum TaskGroupExecuteMode {
    /**
     * 0串行执行
     * 1并行执行
     */
    SEQUENTIAL(0),PARALLEL(1);
    @JsonValue
    @EnumValue
    private final Integer val;
    TaskGroupExecuteMode(Integer val){
        this.val = val;
    }
}
