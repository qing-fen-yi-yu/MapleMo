package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.po.TaskGroup;
import com.guilu.mapper.TaskGroupMapper;
import com.guilu.service.ITaskGroupService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.ObjectUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 任务组配置表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@Service
public class TaskGroupServiceImpl extends ServiceImpl<TaskGroupMapper, TaskGroup> implements ITaskGroupService {

    @Override
    public Wrapper<TaskGroup> createGroupQueryWrapper(TaskGroupQueryDto taskGroupQueryDto) {
        LambdaQueryChainWrapper<TaskGroup> wrapper = lambdaQuery().eq(TaskGroup::getDeleted,'0');
        Long groupId = taskGroupQueryDto.getGroupId();
        LocalDateTime groupCreateTime = taskGroupQueryDto.getGroupCreateTimeStart();
        LocalDateTime groupCreateTimeEnd = taskGroupQueryDto.getGroupCreateTimeEnd();
        Integer status = taskGroupQueryDto.getStatus();
        if(ObjectUtils.isNotEmpty(status)){
            wrapper.eq(TaskGroup::getStatus,status);
        }
        if(ObjectUtils.isNotEmpty(groupId)){
            wrapper.eq(TaskGroup::getId,groupId);
        }
        if(ObjectUtils.isNotEmpty(groupCreateTime)){
            wrapper.ge(TaskGroup::getCreatedAt,groupCreateTime);
        }
        if(ObjectUtils.isNotEmpty(groupCreateTimeEnd)){
            wrapper.le(TaskGroup::getCreatedAt,groupCreateTimeEnd);
        }
        return wrapper;
    }
}
