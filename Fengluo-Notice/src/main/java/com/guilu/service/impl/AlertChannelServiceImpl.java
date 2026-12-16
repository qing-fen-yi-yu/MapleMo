package com.guilu.service.impl;

import com.guilu.domain.po.AlertChannel;
import com.guilu.domain.po.ChannelConfig.MailConfig;
import com.guilu.enums.ChannelType;
import com.guilu.mapper.AlertChannelMapper;
import com.guilu.service.IAlertChannelService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.ChannelRequestUtils;
import com.guilu.utils.MailUtils;
import org.springframework.stereotype.Service;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * <p>
 * 告警渠道配置表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Service
public class AlertChannelServiceImpl extends ServiceImpl<AlertChannelMapper, AlertChannel> implements IAlertChannelService {

    @Override
    public void testById(Long channelId) {
        AlertChannel channel = getById(channelId);
        test(channel);
    }

    @Override
    public void test(AlertChannel alertChannel) {
        ChannelType channelType = alertChannel.getChannelType();
        String configJson = alertChannel.getConfigJson();
        if(channelType == ChannelType.MAIL){
            MailUtils.sendTest(configJson, MailConfig.class);
        }
        Integer timeout = alertChannel.getTimeout();
        HttpClient httpClient = ChannelRequestUtils.createHttpClient(timeout);
        HttpRequest httpRequest =
                ChannelRequestUtils.createHttpRequest(channelType, configJson, "MMo枫落知秋(*ˊ˘ˋ*)", "这是一条测试消息");
        httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString());
    }

}
