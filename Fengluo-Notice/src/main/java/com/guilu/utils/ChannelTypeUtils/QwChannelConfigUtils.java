package com.guilu.utils.ChannelTypeUtils;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.guilu.domain.po.ChannelConfig.RebotConfig.BasicRobotConfig;
import com.guilu.utils.JsonUtils;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class QwChannelConfigUtils extends ChannelConfigUtils {
    private final String DEFAULTWEBHOOKURL = "https://qyapi.weixin.qq.com/cgi-bin/webhook/send";

    @Override
    public void setChannelBody(HttpRequest.Builder requestBuilder,String title,String content,String configJson) {
        BasicRobotConfig config = JsonUtils.toBean(configJson, BasicRobotConfig.class);
        List<String> receivers = config.getReceivers();
        String at = "";
        if(receivers != null && !receivers.isEmpty()){
            at = filterAtUserID(receivers).stream()
                    .map(uid -> "<@" + uid + ">")
                    .collect(Collectors.joining(" "));
        }
        if(!at.isBlank()){
            content += "\n"+at;
        }
        String body = JSONUtil.createObj()
                            .set("msgtype","markdown")
                            .set("markdown",
                                    JSONUtil.createObj().set("content","## "+title+"\n"+content))
                            .toString();
        HttpRequest.BodyPublisher bodyPublisher = HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        requestBuilder.POST(bodyPublisher);
    }

    @Override
    public void setChannelUrl(HttpRequest.Builder requestBuilder,String configJson) {
        BasicRobotConfig bConfig = JsonUtils.toBean(configJson, BasicRobotConfig.class);
        String url = bConfig.getUrl()+"?key="+bConfig.getKey();
        requestBuilder.uri(URI.create(url));
    }

    @Override
    public void setChannelHeaders(HttpRequest.Builder requestBuilder,String configJson) {
        setDefaultHeader(requestBuilder);
    }

    @Override
    public String getDefaultWEBHOOKURL() {
        return this.DEFAULTWEBHOOKURL;
    }
    @Override
    public boolean validResponse(HttpResponse<String> stringHttpResponse) {
        return validBasicResponse(stringHttpResponse)&&
                JsonUtils.parseObj(stringHttpResponse.body()).get("errcode").equals(0);
    }
}
