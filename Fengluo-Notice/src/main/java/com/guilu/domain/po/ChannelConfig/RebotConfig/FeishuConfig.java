package com.guilu.domain.po.ChannelConfig.RebotConfig;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FeishuConfig extends BasicRobotConfig {
    //加密密钥
    private String secret;
    //关键词
    private String keyWord;
}
