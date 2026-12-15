package com.guilu.domain.po.ChannelConfig;

import com.guilu.utils.StringUtils;
import lombok.Data;

@Data
public class DefineConfig {
    private String method;
    private String webhookUrl;
    private String headers;
    private String body;
    public boolean validDefineConfig(){
        if(StringUtils.isBlank(method) || StringUtils.isBlank(webhookUrl)){
            return false;
        }
        return isMethod(method);
    }
    private boolean isMethod(String method){
        method = method.toUpperCase();
        return method.equals("GET") || method.equals("POST") || method.equals("PUT") || method.equals("DELETE");
    }
}
