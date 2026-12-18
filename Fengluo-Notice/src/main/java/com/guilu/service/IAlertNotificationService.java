package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertNotificationQueryDto;
import com.guilu.domain.po.AlertNotification;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 告警通知发送记录表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface IAlertNotificationService extends IService<AlertNotification> {

    Page<AlertNotification> pageQuery(AlertNotificationQueryDto alertNotificationQueryDto);
}
