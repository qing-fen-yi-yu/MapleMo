package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertRuleChannelQueryDto;
import com.guilu.domain.po.AlertRule;
import com.guilu.domain.po.AlertRuleChannel;
import com.guilu.domain.query.QueryPage;
import com.guilu.mapper.AlertRuleChannelMapper;
import com.guilu.service.IAlertChannelService;
import com.guilu.service.IAlertRuleChannelService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.service.IAlertRuleService;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 规则-渠道配置表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Service
@RequiredArgsConstructor
public class AlertRuleChannelServiceImpl extends ServiceImpl<AlertRuleChannelMapper, AlertRuleChannel> implements IAlertRuleChannelService {
    private final IAlertRuleService ruleService;
    private final IAlertChannelService channelService;

    private final QueryCreateUtils<AlertRuleChannel> queryCreateUtils = new QueryCreateUtils<>();
    @Override
    public Page<AlertRuleChannel> pageQueryRuleChannel(AlertRuleChannelQueryDto alertRuleChannelQueryDto) {
        QueryPage page = alertRuleChannelQueryDto.getPage();
        QueryWrapper<AlertRuleChannel> alertRuleChannelQueryWrapper = queryCreateUtils.generateQueryWrapper(alertRuleChannelQueryDto);
        return page(new Page<>(page.getCurrent(),page.getPageSize()),alertRuleChannelQueryWrapper);
    }

    @Override
    public void testRuleChannel(Long id) {
        AlertRuleChannel byId = getById(id);
        Long channelId = byId.getChannelId();
        Long ruleId = byId.getRuleId();
        AlertRule rule = ruleService.getById(ruleId);
        channelService.sendInfo(channelId,"**测试关联信息**",
                rule.getSeverity().getName()+":"+rule.getRuleName()+"规则测试触发");
    }
}
