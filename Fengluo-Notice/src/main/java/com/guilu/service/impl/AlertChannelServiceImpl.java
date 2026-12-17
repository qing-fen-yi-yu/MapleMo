package com.guilu.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertChannelPageQueryDTO;
import com.guilu.domain.po.AlertChannel;
import com.guilu.domain.po.ChannelConfig.MailConfig;
import com.guilu.domain.query.QueryPage;
import com.guilu.enums.ChannelType;
import com.guilu.mapper.AlertChannelMapper;
import com.guilu.service.IAlertChannelService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.ChannelRequestUtils;
import com.guilu.utils.MailUtils;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import org.springframework.stereotype.Service;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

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
    private final QueryCreateUtils<AlertChannel> queryCreateUtils = new QueryCreateUtils<>();
    @Override
    public void testById(Long channelId) {
        AlertChannel channel = getById(channelId);
        test(channel);
    }

    @Override
    public void test(AlertChannel alertChannel) {
        sendInfo(alertChannel,"MMo枫落知秋(*ˊ˘ˋ*)", "这是一条测试消息");
    }

    @Override
    public Page<AlertChannel> pageQueryChannel(AlertChannelPageQueryDTO alertChannelPageQueryDTO) {
        QueryPage pageDto = alertChannelPageQueryDTO.getPage();
        return page(new Page<>(pageDto.getCurrent(),pageDto.getPageSize()),
                queryCreateUtils.generateQueryWrapper(alertChannelPageQueryDTO));
    }

    @Override
    public boolean sendInfo(ChannelType channelType, String configJson,long timeout ,String title, String content) {
        if(channelType == ChannelType.MAIL){
            return MailUtils.sendTest(configJson, MailConfig.class);
        }
        HttpClient httpClient = ChannelRequestUtils.createHttpClient(timeout);
        HttpRequest httpRequest =
                ChannelRequestUtils.createHttpRequest(channelType, configJson, "MMo枫落知秋(*ˊ˘ˋ*)", "这是一条测试消息");
        CompletableFuture<HttpResponse<String>> response =
                httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString());
        try {
            return channelType.getChannelConfigUtils().validResponse(response.get());
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean sendInfo(AlertChannel alertChannel,String title,String content) {
        return sendInfo(alertChannel.getChannelType(),alertChannel.getConfigJson(),alertChannel.getTimeout(),title,content);
    }

    @Override
    public boolean sendInfo(Long id, String title, String content) {
        return sendInfo(getById(id),title,content);
    }

}
