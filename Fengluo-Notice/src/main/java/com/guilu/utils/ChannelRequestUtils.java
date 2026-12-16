package com.guilu.utils;

import com.guilu.domain.po.ChannelConfig.DefineConfig;
import com.guilu.enums.ChannelType;
import com.guilu.exception.BusinessException.BadDataException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;

public class ChannelRequestUtils {
    /**
     * 消息体全部进行UTF8
     * return 根据channelType与configJson构建请求,并对进行发送的信息转换为UTF8编码格式
     */
    public static HttpRequest createHttpRequest(ChannelType channelType,String configJson,String title,String content){
        return channelType.getChannelConfigUtils().createHttpRequest(configJson,title,content);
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
    public static String encryptSHA256Sign(String secret,long timestamp){
        try {
            String stringToSign = timestamp + "\n" + secret;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signData = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(signData);
        } catch (InvalidKeyException | NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
