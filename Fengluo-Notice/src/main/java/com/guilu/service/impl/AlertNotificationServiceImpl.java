package com.guilu.service.impl;

import com.guilu.domain.po.AlertNotification;
import com.guilu.mapper.AlertNotificationMapper;
import com.guilu.service.IAlertNotificationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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

}
