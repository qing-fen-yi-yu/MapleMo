package com.guilu.utils.ChannelTypeUtils;

import com.guilu.domain.po.AlertChannel;
import com.guilu.domain.po.ChannelConfig.RebotConfig.BasicRobotConfig;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.utils.CollUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;
import lombok.Getter;
import lombok.Setter;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Objects;

@Setter
@Getter
public abstract class ChannelConfigUtils {
    public abstract void setChannelBody(HttpRequest.Builder requestBuilder,String title,String content,String configJson);
    public abstract void setChannelUrl(HttpRequest.Builder requestBuilder,String configJson);
    public abstract void setChannelHeaders(HttpRequest.Builder requestBuilder,String configJson);
    public abstract String getDefaultWEBHOOKURL();

    public boolean validChannelInfo(AlertChannel channel){
        validBasicConfig(channel);
        String configJson = channel.getConfigJson();
        BasicRobotConfig robotConfig = JsonUtils.toBean(configJson, BasicRobotConfig.class);
        if(StringUtils.isBlank(robotConfig.getUrl())){
            robotConfig.setUrl(getDefaultWEBHOOKURL());
        }
        channel.setConfigJson(JsonUtils.parse(robotConfig).toJSONString(0));
        return robotConfig.validBasicConfig();
    }
    public HttpRequest createHttpRequest(String configJson,String title,String content){
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder();
        setRequestBuilderChannelInfo(requestBuilder,configJson,title,content);
        return requestBuilder.build();
    }
    public void setRequestBuilderChannelInfo(HttpRequest.Builder requestBuilder ,String configJson,String title,String content){
        setChannelBody(requestBuilder,title,content,configJson);
        setChannelUrl(requestBuilder,configJson);
        setChannelHeaders(requestBuilder,configJson);
    }

    public void setDefaultHeader(HttpRequest.Builder requestBuilder) {
        requestBuilder.setHeader("Content-Type","application/json");
    }
    public void validBasicConfig(AlertChannel channel){
        String configJson = channel.getConfigJson();
        if(StringUtils.isBlank(configJson)){
            throw new BadDataException("消息推送配置禁止为空");
        }
    }

    public abstract boolean validResponse(HttpResponse<String> stringHttpResponse);
    public boolean validBasicResponse(HttpResponse<String> response){
        return response.statusCode() == 200;
    }
    public List<String> filterAtUserID(List<String> userIDs){
        if(userIDs == null || userIDs.isEmpty()){
            return CollUtils.emptyList();
        }
        return userIDs.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty()).toList();
    }
}
