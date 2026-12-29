package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertRulePageQueryDto;
import com.guilu.domain.po.AlertRule;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guilu.enums.AlertSeverityType;

import java.util.List;

/**
 * <p>
 * 告警规则表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface IAlertRuleService extends IService<AlertRule> {

    Page<AlertRule> pageQuery(AlertRulePageQueryDto alertRulePageQueryDto);

    boolean removeByGroupId(Long id);

    List<AlertRule> getCurActiveRule();
}
