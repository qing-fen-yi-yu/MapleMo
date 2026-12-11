package com.guilu.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.dto.task.TaskGroupRunRequest;
import com.guilu.domain.po.TaskDefinition;
import com.guilu.domain.po.TaskGroup;
import com.guilu.domain.po.TaskGroupRelation;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.mapper.TaskGroupMapper;
import com.guilu.mapper.TaskGroupRelationMapper;
import com.guilu.serverClient.client.TaskClient;
import com.guilu.service.ITaskDefinitionService;
import com.guilu.service.ITaskGroupService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/**
 * <p>
 * 任务组配置表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@Service
@RequiredArgsConstructor
public class TaskGroupServiceImpl extends ServiceImpl<TaskGroupMapper, TaskGroup> implements ITaskGroupService {
    private final ITaskDefinitionService taskDefinitionService;
    private final TaskGroupRelationMapper relationMapper;
    private final TaskClient taskClient;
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

    @Override
    public List<TaskExecutionVo> runTaskGroup(Long groupId, String service, String instanceConfig,Boolean test) {
        List<TaskGroupRelation> taskGroupRelations =
                relationMapper.selectList(new QueryWrapper<TaskGroupRelation>()
                        .eq("group_id",groupId).orderByAsc("sort"));
        TaskGroupRunRequest taskGroupRunRequest =
                new TaskGroupRunRequest(new HashMap<>(taskGroupRelations.size()),groupId,test);
        for (TaskGroupRelation taskGroupRelation : taskGroupRelations) {
            Long id = taskGroupRelation.getId();
            List<Long> depencyTask =
                    Arrays.stream(taskGroupRelation.getDependencyTaskId().split(","))
                            .map(Long::parseLong).toList();
            taskGroupRunRequest.getTaskIds().put(id,depencyTask);
        }
        return taskClient.runTaskGroup(taskGroupRunRequest,service,instanceConfig);
    }

    @Override
    public Boolean cancelTaskGroup(Long groupId, String service, String instanceConfig,Boolean isRemove) {
        return taskClient.cancelTaskGroup(groupId,service,instanceConfig,isRemove);
    }

    @Override
    @Transactional
    public boolean removeById(Serializable id) {
        List<Long> groupTaskIds = relationMapper.getGroupTaskIds((Long)id);
        TaskDefinition exTG = taskDefinitionService.lambdaQuery().eq(TaskDefinition::getId, id)
                .eq(TaskDefinition::getDeleted, 0)
                .eqSql(TaskDefinition::getInstanceConfig, "is not null")
                .list().iterator().next();
        //先取消远程任务再删除
        Boolean b = cancelTaskGroup((Long) id, exTG.getService(), exTG.getInstanceConfig(),true);
        if(b){
            if(super.removeById(id)){
                relationMapper.removeGroupId((Long) id);
                //取消任务组任务调度
            }
        }
       return true;
    }
}
