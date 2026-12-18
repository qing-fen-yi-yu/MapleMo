package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guilu.domain.dto.AlertEventQueryDto;
import com.guilu.domain.po.AlertEvent;

/**
 * <p>
 * 告警事件记录表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface IAlertEventService extends IService<AlertEvent> {

    Page<AlertEvent> pageQueryEvent(AlertEventQueryDto alertEventQueryDto);
}
