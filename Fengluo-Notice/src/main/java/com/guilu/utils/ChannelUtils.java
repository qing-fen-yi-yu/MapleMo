package com.guilu.utils;

import cn.hutool.json.JSONUtil;
import com.guilu.domain.po.ChannelConfig.DefineConfig;
import com.guilu.enums.ChannelType;
import com.guilu.exception.BusinessException.BadDataException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class ChannelUtils {
    /**
     * 消息体全部进行UTF8
     * return 根据channelType与configJson构建请求,并对进行发送的信息转换为UTF8编码格式
     */
    public static HttpRequest createHttpRequest(ChannelType channelType,String url,String configJson,String title,String content){
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url));
        setChannelBody(requestBuilder,channelType,configJson,title,content);
        setChannelHeader(requestBuilder,channelType,configJson);
        return requestBuilder.build();
    }

    /**
     * 根据HttpRequestBuilder设置请求体
     * @param requestBuilder HttpRequestBuilder
     * @param channelType 渠道类型
     * @param configJson 合法json配置
     * @param title 发送的title
     * @param content 发送的内容
     */
    public static void setChannelBody(HttpRequest.Builder requestBuilder,ChannelType channelType,
                                      String configJson,String title,String content){
        String body = createBody(channelType,configJson,title,content);
        HttpRequest.BodyPublisher bodyPublisher = HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        switch (channelType){
            case DING : case WECOM : case FEISHU :
                requestBuilder.POST(bodyPublisher);
            case DEFINE:
                setDefineRequestMethod(requestBuilder,configJson,body);
        }
    }
    //todo 请求头
    public static void setChannelHeader(HttpRequest.Builder requestBuilder,ChannelType channelType,String configJson){
    }

    //根据channelType创建对应的body
    public static String createBody(ChannelType channelType,String configJson,String title,String content){
        return switch (channelType){
            case DING -> mdDingContent(title,content);
            case FEISHU -> richContent(title,content);
            case WECOM -> mdQwContent(title,content);
            case DEFINE -> defineContent(title,content,configJson);
            default -> throw new BadDataException("暂不支持该类型");
        };
    }

    /**
     * 钉钉格式body消息
     */
    public static String mdDingContent(String title,String content){
        return JSONUtil.createObj()
                .set("msgtype","markdown")
                .set("markdown",
                        JSONUtil.createObj()
                                .set("title",title)
                                .set("text",content))
                .toString();
    }
    /**
     * 企业微信body消息
     */
    public static String mdQwContent(String title,String content){
        return JSONUtil.createObj()
                .set("msgtype","markdown")
                .set("markdown",
                        JSONUtil.createObj().set("content","##"+title+"\n"+content))
                .toString();
    }

    /**
     * 飞书富文本消息
     */
    public static String richContent(String title,String content){
        return JSONUtil.createObj()
                .set("msg_type","post")
                .set("content",
                        JSONUtil.createObj().set("post",JSONUtil.createObj().set("zh_cn",
                                JSONUtil.createObj().set("title",title)
                                        .set("content",content)
                        )))
                .toString();
    }
    /**
     * 自定义发送信息
     */
    public static String defineContent(String title,String content,String configJson){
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
        return body;
    }
    public static void setDefineRequestMethod(HttpRequest.Builder requestBuilder,String configJson,String body){
        DefineConfig bean = JsonUtils.toBean(configJson, DefineConfig.class);
        switch (bean.getMethod()){
            case "GET": requestBuilder.GET();
            case "POST": requestBuilder.POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            case "PUT": requestBuilder.PUT(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            case "DELETE": requestBuilder.DELETE();
            default: throw new BadDataException("无法识别该请求方法");
        }
    }

    /**
     * 创建client
     */
    public static HttpClient createHttpClient(long seconds){
        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(seconds))
                .build();
    }
}
