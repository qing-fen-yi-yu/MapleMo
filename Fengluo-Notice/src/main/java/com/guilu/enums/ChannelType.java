package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.guilu.utils.ChannelTypeUtils.*;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
public enum ChannelType {
    MAIL(0, null),
    WECOM(1,new QwChannelConfigUtils()),
    DING(2, new DingChannelConfigUtils()),
    FEISHU(3, new FeishuChannelConfigUtils()),
    DEFINE(4,new DefineChannelConfigUtils());

    @JsonValue
    @EnumValue
    private final Integer val;
    private final ChannelConfigUtils channelConfigUtils;
    ChannelType(Integer val,ChannelConfigUtils channelConfigUtils){
        this.channelConfigUtils = channelConfigUtils;
        this.val = val;
    }

}
