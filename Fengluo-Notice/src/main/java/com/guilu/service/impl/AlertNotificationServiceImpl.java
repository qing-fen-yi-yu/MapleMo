package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertNotificationQueryDto;
import com.guilu.domain.po.AlertNotification;
import com.guilu.domain.query.QueryPage;
import com.guilu.mapper.AlertNotificationMapper;
import com.guilu.service.IAlertNotificationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 告警通知发送记录表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Service
public class AlertNotificationServiceImpl extends ServiceImpl<AlertNotificationMapper, AlertNotification> implements IAlertNotificationService {
    private final QueryCreateUtils<AlertNotification> queryCreateUtils = new QueryCreateUtils<>();
    @Override
    public Page<AlertNotification> pageQuery(AlertNotificationQueryDto alertNotificationQueryDto) {
        QueryPage page = alertNotificationQueryDto.getPage();
        QueryWrapper<AlertNotification> alertNotificationQueryWrapper = queryCreateUtils.generateQueryWrapper(alertNotificationQueryDto);
        return page(new Page<>(page.getCurrent(),page.getPageSize()),alertNotificationQueryWrapper);
    }
}
