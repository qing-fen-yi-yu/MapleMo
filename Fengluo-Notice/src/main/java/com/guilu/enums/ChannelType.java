package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.guilu.domain.po.AlertChannel;
import com.guilu.domain.po.ChannelConfig.DefineConfig;
import com.guilu.domain.po.ChannelConfig.RebotConfig.BasicRobotConfig;
import com.guilu.domain.po.ChannelConfig.MailConfig;
import com.guilu.domain.po.ChannelConfig.RebotConfig.DingConfig;
import com.guilu.domain.po.ChannelConfig.RebotConfig.FeishuConfig;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Function;

@Slf4j
@Getter
public enum ChannelType {
    MAIL(0, channel -> {
        String configJson = channel.getConfigJson();
        MailConfig mailConfig = JsonUtils.toBean(configJson, MailConfig.class);
        if(mailConfig.getPort() != 587 && mailConfig.getPort() != 465){
            throw new BadDataException("不存在该端口");
        }
        if(StringUtils.isBlank(mailConfig.getSendMail()) || StringUtils.isBlank(mailConfig.getHost()) ||
        StringUtils.isBlank(mailConfig.getRecipients())){
            return false;
        }
        return false;
    }),
    WECOM(1, channel -> {
        validBasicConfig(channel,"https://qyapi.weixin.qq.com/cgi-bin/webhook/send");
        String webhookUrl = channel.getWebhookUrl();
        String configJson = channel.getConfigJson();
        BasicRobotConfig robotConfig = JsonUtils.toBean(configJson, BasicRobotConfig.class);
        robotConfig.setUrl(webhookUrl);
        return robotConfig.validBasicConfig();
    }),
    DING(2, channel -> {
        validBasicConfig(channel,"https://oapi.dingtalk.com/robot/send");
        String webhookUrl = channel.getWebhookUrl();
        String configJson = channel.getConfigJson();
        DingConfig config = JsonUtils.toBean(configJson, DingConfig.class);
        config.setUrl(webhookUrl);
        return true;
    }),
    FEISHU(3, channel -> {
        validBasicConfig(channel,"https://open.feishu.cn/open-apis/bot/v2/hook/");
        String configJson = channel.getConfigJson();
        FeishuConfig bean = JsonUtils.toBean(configJson, FeishuConfig.class);
        bean.setUrl(channel.getWebhookUrl());
        return bean.validBasicConfig();
    }),
    DEFINE(4,channel -> {
        validBasicConfig(channel,"");
        String configJson = channel.getConfigJson();
        DefineConfig bean = JsonUtils.toBean(configJson, DefineConfig.class);
        bean.setWebhookUrl(channel.getWebhookUrl());
        return bean.validDefineConfig();
    });

    @JsonValue
    @EnumValue
    private final Integer val;
    private final Function<AlertChannel,Boolean> valid;
    ChannelType(Integer val,Function<AlertChannel,Boolean> valid){
        this.valid = valid;
        this.val = val;
    }
    public static void validBasicConfig(AlertChannel channel,String defaultUrl){
        String webhookUrl = channel.getWebhookUrl();
        if(StringUtils.isBlank(webhookUrl)){
            log.warn("webhook地址为空填写默认消息推送地址");
            channel.setWebhookUrl(defaultUrl);
        }
        String configJson = channel.getConfigJson();
        if(StringUtils.isBlank(configJson)){
            throw new BadDataException("消息推送配置禁止为空");
        }
    }
}
