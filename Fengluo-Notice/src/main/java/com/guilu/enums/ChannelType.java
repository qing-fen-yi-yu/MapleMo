package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum ChannelType {
    MAIL(0),
    WECOM(1),
    DING(2),
    FEISHU(3);

    @JsonValue
    @EnumValue
    private final Integer val;
    ChannelType(Integer val){
        this.val = val;
    }
}
