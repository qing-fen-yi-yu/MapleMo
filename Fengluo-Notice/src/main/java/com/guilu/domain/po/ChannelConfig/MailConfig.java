package com.guilu.domain.po.ChannelConfig;

import lombok.Data;

@Data
public class MailConfig {
    //smtp服务器地址
    private String host;
    //smtp授权码
    private String applyCode;
    //抄送/发送者邮箱
    private String sendMail;
    //收件人邮箱
    private String recipients;
    //是否开启tls加密
    private boolean tls;
    //超时时间
    private long timeout;
}
