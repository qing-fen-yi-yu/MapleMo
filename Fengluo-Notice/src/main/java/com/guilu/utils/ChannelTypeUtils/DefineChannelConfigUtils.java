package com.guilu.utils.ChannelTypeUtils;

import com.guilu.domain.po.ChannelConfig.DefineConfig;
import com.guilu.utils.ChannelRequestUtils;
import com.guilu.utils.JsonUtils;

import java.net.URI;
import java.net.http.HttpRequest;

public class DefineChannelConfigUtils extends ChannelConfigUtils{

    @Override
    public void setChannelBody(HttpRequest.Builder requestBuilder, String title, String content,String configJson) {
        DefineConfig defineConfig = JsonUtils.toBean(configJson, DefineConfig.class);
        String body = defineConfig.getBody();
        boolean titleFlag = false;
        if(body.contains("{{title}}")){
            titleFlag = true;
            body = body.replace("{{title}}", title);
        }
        if(body.contains("{{content}}")){
            if(!titleFlag){
                content = "title:"+title +"\n"+"content:"+content;
            }
            body = body.replace("{{content}}", content);
        }
        ChannelRequestUtils.setDefineRequestMethod(requestBuilder,configJson,body);
    }

    @Override
    public void setChannelUrl(HttpRequest.Builder requestBuilder, String configJson) {
        DefineConfig bean = JsonUtils.toBean(configJson, DefineConfig.class);
        requestBuilder.uri(URI.create(bean.getWebhookUrl()));
    }

    @Override
    public void setChannelHeaders(HttpRequest.Builder requestBuilder,String configJson) {
        DefineConfig bean = JsonUtils.toBean(configJson, DefineConfig.class);
        requestBuilder.headers(bean.getHeaders());
    }

    @Override
    public String getDefaultWEBHOOKURL() {
        return "";
    }
}
