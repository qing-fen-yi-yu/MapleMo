package com.guilu.service.impl;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.po.TaskDefinition;
import com.guilu.domain.po.TaskGroupRelation;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.mapper.TaskDefinitionMapper;
import com.guilu.mapper.TaskGroupRelationMapper;
import com.guilu.service.ITaskGroupRelationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.CollUtils;
import com.guilu.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 任务组-任务关联表 服务实现类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@Service
@RequiredArgsConstructor
public class TaskGroupRelationServiceImpl extends ServiceImpl<TaskGroupRelationMapper, TaskGroupRelation> implements ITaskGroupRelationService {
    private final TaskDefinitionMapper taskDefinitionMapper;

    @Override
    public boolean validTaskRelation(TaskGroupRelation taskGroupRelation) {
        //校验任务Id与Group是否存在
        Long taskId = taskGroupRelation.getTaskId();
        TaskDefinition taskDefinition = taskDefinitionMapper.selectById(taskId);
        TaskGroupRelation one =
                lambdaQuery().eq(TaskGroupRelation::getGroupId, taskGroupRelation.getGroupId())
                        .eq(TaskGroupRelation::getTaskId, taskId).one();
        if(ObjectUtils.isEmpty(one)){
            throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
        }
        if(ObjectUtils.isEmpty(taskDefinition) && taskDefinition.getDeleted() != 1){
            throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
        }
        //如果存在前置任务Id则进行判断
        Long preTaskId = taskGroupRelation.getDependencyTaskId();
        if(ObjectUtils.isNotEmpty(preTaskId)){
            TaskDefinition taskDefinition1 = taskDefinitionMapper.selectById(preTaskId);
            if(ObjectUtils.isEmpty(taskDefinition1)){
                throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
            }
        }
        return true;
    }

    @Transactional
    @Override
    public void removeGroupId(Long groupId) {
        getBaseMapper().removeGroupId(groupId);
    }

    @Override
    public Map<Long,List<TaskGroupRelation>> queryList(TaskGroupQueryDto taskGroupQueryDto, List<Long> groupIds) {
        Long relationId = taskGroupQueryDto.getRelationId();
        if(relationId != null){
            //只查询一条连接记录
            TaskGroupRelation byId = getById(relationId);
            return byId == null ? CollUtils.emptyMap() : Map.of(byId.getGroupId(),List.of(byId));
        }

        LambdaQueryChainWrapper<TaskGroupRelation> lambdaQuery = lambdaQuery();
        Long relationTaskId = taskGroupQueryDto.getRelationTaskId();
        Long dependencyTaskId = taskGroupQueryDto.getDependencyTaskId();
        lambdaQuery.eq(ObjectUtils.isNotEmpty(relationTaskId), TaskGroupRelation::getTaskId, relationTaskId)
                .eq(ObjectUtils.isNotEmpty(dependencyTaskId), TaskGroupRelation::getDependencyTaskId, dependencyTaskId);
        //如果groupId为null表明存在多项group
        Long groupId = taskGroupQueryDto.getGroupId();
        if(groupId != null){
            lambdaQuery.eq(TaskGroupRelation::getGroupId, groupId);
        } else if(groupIds != null){
            //使用in查询group
            lambdaQuery.in(TaskGroupRelation::getGroupId, groupIds);
        }
        List<TaskGroupRelation> list = lambdaQuery.list();
        if(list.isEmpty()){
            return Map.of();
        }
        Map<Long,List<TaskGroupRelation>> relationMaps = new HashMap<>();
        list.forEach(taskGroupRelation -> {
            List<TaskGroupRelation> relationRecord =
                    relationMaps.getOrDefault(taskGroupRelation.getGroupId(), new ArrayList<>());
            relationRecord.add(taskGroupRelation);
        });
        return relationMaps;
    }
}
