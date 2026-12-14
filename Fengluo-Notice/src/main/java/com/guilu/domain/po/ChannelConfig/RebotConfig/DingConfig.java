package com.guilu.domain.po.ChannelConfig.RebotConfig;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class DingConfig extends BasicRobotConfig{
    //密钥
    private String secret;
    //关键词
    private String keyword;
}
