package com.guilu.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertGroupQueryDto;
import com.guilu.domain.po.AlertGroup;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 告警分组 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface IAlertGroupService extends IService<AlertGroup> {

    void enableGroup(Long id);

    void removeWithRule(Long id);

    void removeGroup(Long id);

    Page<AlertGroup> pageQuery(AlertGroupQueryDto alertGroupQueryDto);
}
