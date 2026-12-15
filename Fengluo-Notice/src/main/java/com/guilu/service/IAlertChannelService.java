package com.guilu.service;

import com.guilu.domain.po.AlertChannel;
import com.baomidou.mybatisplus.extension.service.IService;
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
}
