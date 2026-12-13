package com.guilu.service.impl;

import com.guilu.domain.po.AlertEvent;
import com.guilu.mapper.AlertEventMapper;
import com.guilu.service.IAlertEventService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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

}
