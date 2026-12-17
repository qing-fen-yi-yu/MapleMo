package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum AlertStatus {
    WARNING(0),RECOVERED(1),CONFIRMED(2),CLOSED(3);
    @JsonValue
    @EnumValue
    private final Integer value;
    AlertStatus(Integer value) {
        this.value = value;
    }
}
