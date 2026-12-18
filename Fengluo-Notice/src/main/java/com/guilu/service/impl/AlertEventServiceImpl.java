package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertEventQueryDto;
import com.guilu.domain.po.AlertEvent;
import com.guilu.domain.query.QueryPage;
import com.guilu.mapper.AlertEventMapper;
import com.guilu.service.IAlertEventService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 告警事件记录表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Service
public class AlertEventServiceImpl extends ServiceImpl<AlertEventMapper, AlertEvent> implements IAlertEventService {
    private final QueryCreateUtils<AlertEvent> queryCreateUtils = new QueryCreateUtils<>();
    @Override
    public Page<AlertEvent> pageQueryEvent(AlertEventQueryDto alertEventQueryDto) {
        QueryWrapper<AlertEvent> alertEventQueryWrapper = queryCreateUtils.generateQueryWrapper(alertEventQueryDto);
        QueryPage page = alertEventQueryDto.getPage();
        return page(new Page<>(page.getCurrent(),page.getPageSize()),alertEventQueryWrapper);
    }
}
