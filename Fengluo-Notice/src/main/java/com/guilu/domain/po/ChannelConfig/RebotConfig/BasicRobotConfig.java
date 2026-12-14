package com.guilu.domain.po.ChannelConfig.RebotConfig;

import com.guilu.utils.StringUtils;
import lombok.Data;

/**
 * 基础机器人消息配置
 */
@Data
public class BasicRobotConfig {
    private String url;
    private String key;
    public boolean validBasicConfig(){
        return !StringUtils.isBlank(url) && !StringUtils.isBlank(key);
    }
}
