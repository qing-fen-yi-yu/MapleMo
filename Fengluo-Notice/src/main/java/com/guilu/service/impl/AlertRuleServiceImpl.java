package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertRulePageQueryDto;
import com.guilu.domain.po.AlertRule;
import com.guilu.domain.query.QueryPage;
import com.guilu.mapper.AlertRuleChannelMapper;
import com.guilu.mapper.AlertRuleMapper;
import com.guilu.service.IAlertRuleService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 告警规则表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Service
@RequiredArgsConstructor
public class AlertRuleServiceImpl extends ServiceImpl<AlertRuleMapper, AlertRule> implements IAlertRuleService {
    private final QueryCreateUtils<AlertRule> queryCreateUtils = new QueryCreateUtils<>();

    private final AlertRuleChannelMapper alertRuleChannelMapper;

    @Override
    public Page<AlertRule> pageQuery(AlertRulePageQueryDto alertRulePageQueryDto) {
        QueryWrapper<AlertRule> alertRuleQueryWrapper = queryCreateUtils.generateQueryWrapper(alertRulePageQueryDto);
        QueryPage page = alertRulePageQueryDto.getPage();
        return page(new Page<>(page.getCurrent(),page.getPageSize()), alertRuleQueryWrapper);
    }

    @Transactional
    @Override
    public boolean removeByGroupId(Long groupId) {
        List<Long> ruleIds = lambdaQuery().select(AlertRule::getId)
                .eq(AlertRule::getGroupId, groupId).list().stream().map(AlertRule::getId).toList();
        alertRuleChannelMapper.deleteByRuleIds(ruleIds);
        return true;
    }

    @Override
    public List<AlertRule> getCurActiveRule() {
        return lambdaQuery()
                .eq(AlertRule::getDeleted,0)
                .eq(AlertRule::getEnabled,1)
                .and(lambdaQueryWrapper-> lambdaQueryWrapper
                        .eq(AlertRule::getMuteEnabled, 0)
                        .or(chain->{
                            chain.eq(AlertRule::getMuteEnabled,1)
                                    .lt(AlertRule::getMuteStart, LocalDateTime.now())
                                    .gt(AlertRule::getMuteEnd, LocalDateTime.now());
                        })).list();
    }
}
