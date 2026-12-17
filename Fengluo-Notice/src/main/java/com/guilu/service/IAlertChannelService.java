package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertChannelPageQueryDTO;
import com.guilu.domain.po.AlertChannel;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guilu.enums.ChannelType;
import jakarta.validation.Valid;

/**
 * <p>
 * 告警渠道配置表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface IAlertChannelService extends IService<AlertChannel> {

    void testById(Long channelId);

    void test(@Valid AlertChannel alertChannel);

    Page<AlertChannel> pageQueryChannel(AlertChannelPageQueryDTO alertChannelPageQueryDTO);

    boolean sendInfo(ChannelType channelType, String configJson,long timeout ,String title, String content);
    boolean sendInfo(AlertChannel alertChannel,String title,String content);
    boolean sendInfo(Long id,String title,String content);
}
