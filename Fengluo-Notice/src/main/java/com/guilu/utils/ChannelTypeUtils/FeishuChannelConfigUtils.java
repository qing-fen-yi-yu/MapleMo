package com.guilu.utils.ChannelTypeUtils;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.guilu.domain.po.ChannelConfig.RebotConfig.FeishuConfig;
import com.guilu.utils.ChannelRequestUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class FeishuChannelConfigUtils extends ChannelConfigUtils {
    private final String DEFAULTWEBHOOKURL = "https://open.feishu.cn/open-apis/bot/v2/hook/";

    @Override
    public void setChannelBody(HttpRequest.Builder requestBuilder, String title, String content,String configJson) {
        FeishuConfig fsConfig = JsonUtils.toBean(configJson, FeishuConfig.class);
        String secret = fsConfig.getSecret();
        JSONObject json = JSONUtil.createObj();
        if(secret != null && !secret.isBlank()){
            long timestamp = System.currentTimeMillis();
            json.set("timestamp",timestamp)
                    .set("sign", ChannelRequestUtils.encryptSHA256Sign(secret,timestamp));
        }
        if(StringUtils.isNotBlank(fsConfig.getKeyWord())){
            content+="\nkeyword"+fsConfig.getKeyWord();
        }
        String[] lines = content.split("\\r?\\n");

        JSONArray paragraphArray = JSONUtil.createArray();
        JSONArray contentBody = JSONUtil.createArray();
        for (String line : lines) {
            contentBody.set(JSONUtil.createObj().set("tag", "text").set("text", line));
        }
        //at功能
        List<String> receivers = fsConfig.getReceivers();
        List<String> list = filterAtUserID(receivers);
        if(list.isEmpty()){
            contentBody.set(JSONUtil.createObj().set("tag","at").set("user_id","all"));
        } else {
            receivers.forEach(receiver -> contentBody.set(JSONUtil.createObj().set("tag","at").set("user_id",receiver)));
        }
        paragraphArray.set(contentBody);
        JSONObject postContent = JSONUtil.createObj()
                .set("title", title)
                .set("content", paragraphArray);

        String body = json
                .set("msg_type", "post")
                .set("content", JSONUtil.createObj()
                        .set("post", JSONUtil.createObj()
                                .set("zh_cn", postContent)))
                .toString();
        HttpRequest.BodyPublisher bodyPublisher = HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        requestBuilder.POST(bodyPublisher);
    }

    @Override
    public void setChannelUrl(HttpRequest.Builder requestBuilder, String configJson) {
        FeishuConfig bean = JsonUtils.toBean(configJson, FeishuConfig.class);
        String url = bean.getUrl();
        String key = bean.getKey();
        if(key != null && !key.isBlank()){
            url+="/"+key;
        }
        System.out.println(url);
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
        System.out.println(stringHttpResponse.body());
        return validBasicResponse(stringHttpResponse) &&
                JsonUtils.parseObj(stringHttpResponse.body()).get("code").equals(0);
    }
}
