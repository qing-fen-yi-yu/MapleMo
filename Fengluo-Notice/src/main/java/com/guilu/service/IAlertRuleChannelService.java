package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertRuleChannelQueryDto;
import com.guilu.domain.po.AlertRuleChannel;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 规则-渠道配置表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface IAlertRuleChannelService extends IService<AlertRuleChannel> {

    Page<AlertRuleChannel> pageQueryRuleChannel(AlertRuleChannelQueryDto alertRuleChannelQueryDto);

    void testRuleChannel(Long id);
}
