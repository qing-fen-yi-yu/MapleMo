package com.guilu.utils.ChannelTypeUtils;

import cn.hutool.json.JSONUtil;
import com.guilu.domain.po.ChannelConfig.RebotConfig.DingConfig;
import com.guilu.utils.ChannelRequestUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class DingChannelConfigUtils extends ChannelConfigUtils {
    private final String DEFAULTWEBHOOKURL = "https://oapi.dingtalk.com/robot/send";

    @Override
    public void setChannelBody(HttpRequest.Builder requestBuilder, String title, String content,String configJson) {
        DingConfig bean = JsonUtils.toBean(configJson, DingConfig.class);
        if(StringUtils.isNotBlank(bean.getKeyword())){
            content+="\nkeyword"+bean.getKeyword();
        }
        String body = JSONUtil.createObj()
                .set("msgtype","markdown")
                .set("markdown",
                        JSONUtil.createObj()
                                .set("title",title)
                                .set("text",content))
                .toString();
        HttpRequest.BodyPublisher bodyPublisher = HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        requestBuilder.POST(bodyPublisher);
    }

    @Override
    public void setChannelUrl(HttpRequest.Builder requestBuilder, String configJson) {
        DingConfig DConfig = JsonUtils.toBean(configJson, DingConfig.class);
        String secret = DConfig.getSecret();
        String url = DConfig.getUrl() + "?access_token="+DConfig.getKey();
        if(secret != null && !secret.isBlank()){
            long timestamp = System.currentTimeMillis();
            String sign = ChannelRequestUtils.encryptSHA256Sign(secret,timestamp);
            url+="&timestamp="+timestamp+"&sign="+sign;
        }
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
