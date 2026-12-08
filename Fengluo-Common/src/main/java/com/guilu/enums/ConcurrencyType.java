package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ConcurrencyType {
    ENEBLE(0),DISABLE(1);
    @JsonValue
    @EnumValue
    private Integer value;
    ConcurrencyType(Integer value) {
        this.value = ordinal();
    }
}
