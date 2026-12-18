package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.dto.AlertGroupQueryDto;
import com.guilu.domain.po.AlertGroup;
import com.guilu.domain.po.AlertRule;
import com.guilu.domain.query.QueryPage;
import com.guilu.exception.BusinessException.SQLOptionalException;
import com.guilu.mapper.AlertGroupMapper;
import com.guilu.service.IAlertGroupService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.service.IAlertRuleService;
import com.guilu.utils.queryUtil.QueryCreateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;

/**
 * <p>
 * 告警分组 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Service
@RequiredArgsConstructor
public class AlertGroupServiceImpl extends ServiceImpl<AlertGroupMapper, AlertGroup> implements IAlertGroupService {
    private final IAlertRuleService ruleService;

    private final QueryCreateUtils<AlertGroup> queryCreateUtils = new QueryCreateUtils<>();

    @Transactional
    @Override
    public void enableGroup(Long id) {
        AlertGroup group = getOne(new LambdaQueryWrapper<AlertGroup>()
                .eq(AlertGroup::getId, id)
                .last("FOR UPDATE"));
        int newStatus = 1 - group.getStatus();
        lambdaUpdate().set(AlertGroup::getStatus, newStatus).eq(AlertGroup::getId, id).update();
        ruleService.lambdaUpdate().set(AlertRule::getEnabled,newStatus).eq(AlertRule::getGroupId, id).update();
    }

    @Transactional
    @Override
    public void removeWithRule(Long id) {
        boolean success =  removeById(id) && ruleService.removeByGroupId(id);
        if(!success){
            throw new SQLOptionalException("数据同步修改失败");
        }
    }

    @Transactional
    @Override
    public void removeGroup(Long id) {
        boolean success = removeById(id) &&
                ruleService.lambdaUpdate().set(AlertRule::getGroupId,0).eq(AlertRule::getGroupId,id).update();
        if(!success){
            throw new SQLOptionalException("数据同步修改失败");
        }
    }

    @Override
    public Page<AlertGroup> pageQuery(AlertGroupQueryDto alertGroupQueryDto) {
        QueryPage page = alertGroupQueryDto.getPage();
        QueryWrapper<AlertGroup> alertGroupQueryWrapper = queryCreateUtils.generateQueryWrapper(alertGroupQueryDto);
        return page(new Page<>(page.getCurrent(),page.getPageSize()),alertGroupQueryWrapper);
    }
}
