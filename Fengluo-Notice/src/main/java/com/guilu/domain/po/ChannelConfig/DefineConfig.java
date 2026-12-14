package com.guilu.domain.po.ChannelConfig;

import com.guilu.utils.StringUtils;
import lombok.Data;

@Data
public class DefineConfig {
    private String method;
    private String webhookUrl;
    private String header;
    private String body;
    public boolean validDefineConfig(){
        if(StringUtils.isBlank(method) || StringUtils.isBlank(webhookUrl)){
            return false;
        }
        return true;
    }
}
