package com.guilu.utils.ChannelTypeUtils;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.guilu.domain.po.ChannelConfig.RebotConfig.FeishuConfig;
import com.guilu.utils.ChannelRequestUtils;
import com.guilu.utils.JsonUtils;

import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;

public class FeishuChannelConfigUtils extends ChannelConfigUtils {
    private final String DEFAULTWEBHOOKURL = "https://open.feishu.cn/open-apis/bot/v2/hook/";

    @Override
    public void setChannelBody(HttpRequest.Builder requestBuilder, String title, String content,String configJson) {
        FeishuConfig fsConfig = JsonUtils.toBean(configJson, FeishuConfig.class);
        String secret = fsConfig.getSecret();
        JSONObject json = JSONUtil.createObj();
        if(!secret.isBlank()){
            long timestamp = System.currentTimeMillis();
            json.set("timestamp",timestamp)
                    .set("sign", ChannelRequestUtils.encryptSHA256Sign(secret,timestamp));
        }
        String body = json
                .set("msg_type","post")
                .set("content",
                        JSONUtil.createObj().set("post",JSONUtil.createObj().set("zh_cn",
                                JSONUtil.createObj().set("title",title)
                                        .set("content",content)
                        )))
                .toString();
        HttpRequest.BodyPublisher bodyPublisher = HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        requestBuilder.POST(bodyPublisher);
    }

    @Override
    public void setChannelUrl(HttpRequest.Builder requestBuilder, String configJson) {
        FeishuConfig bean = JsonUtils.toBean(configJson, FeishuConfig.class);
        requestBuilder.uri(URI.create(bean.getUrl()));
    }

    @Override
    public void setChannelHeaders(HttpRequest.Builder requestBuilder,String configJson) {
        setDefaultHeader(requestBuilder);
    }

    @Override
    public String getDefaultWEBHOOKURL() {
        return this.DEFAULTWEBHOOKURL;
    }
}
