package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 告警级别
 */
@Getter
public enum AlertSeverityType {
    INFO(0,"info"),WARN(1,"warn"),ERROR(2,"error");
    @JsonValue
    @EnumValue
    private final Integer value;
    private final String name;
    AlertSeverityType(Integer value,String name){
        this.value = value;
        this.name = name;
    }
}
