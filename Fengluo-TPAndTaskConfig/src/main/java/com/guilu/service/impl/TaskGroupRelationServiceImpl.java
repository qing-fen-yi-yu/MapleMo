package com.guilu.service.impl;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.po.TaskDefinition;
import com.guilu.domain.po.TaskGroupRelation;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.RequestException.BadRequestException;
import com.guilu.mapper.TaskGroupRelationMapper;
import com.guilu.service.ITaskDefinitionService;
import com.guilu.service.ITaskGroupRelationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilu.utils.CollUtils;
import com.guilu.utils.ObjectUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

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
    private final ITaskDefinitionService taskDefinitionService;

    @Override
    public boolean validTaskRelation(TaskGroupRelation relation) {
        Long taskId = relation.getTaskId();
        Long groupId = relation.getGroupId();
        //关系必须存在
        boolean relationExists = lambdaQuery()
                .eq(TaskGroupRelation::getGroupId, groupId)
                .eq(TaskGroupRelation::getTaskId, taskId)
                .exists();
        if (!relationExists) {
            throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
        }

        //解析前置任务
        List<Long> preTaskIds = getDependencyTaskIds(relation, taskId);

        //一次性查当前任务&前置任务的 TaskDefinition
        List<Long> allTaskIds = new ArrayList<>(preTaskIds.size() + 1);
        allTaskIds.addAll(preTaskIds);
        allTaskIds.add(taskId);

        List<TaskDefinition> taskDefinitions = taskDefinitionService.lambdaQuery()
                .select(TaskDefinition::getId, TaskDefinition::getService,
                        TaskDefinition::getInstanceConfig)
                .in(TaskDefinition::getId, allTaskIds)
                .eq(TaskDefinition::getDeleted, 0)
                .list();
        // 有任务不存在/已删除
        if (taskDefinitions.size() != allTaskIds.size()) {
            throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
        }
        //校验任务实例
        checkTaskInstanceUnify(taskDefinitions);
        if (preTaskIds.isEmpty()) {
            return true;
        }
        //前置任务必须全部属于同一任务组
        List<TaskGroupRelation> relations = lambdaQuery()
                .eq(TaskGroupRelation::getGroupId, groupId)
                .in(TaskGroupRelation::getTaskId, preTaskIds)
                .list();
        if (relations.size() != preTaskIds.size()) {
            return false;
        }

        //执行环检测
        detectCycle(groupId, taskId, preTaskIds);
        return true;
    }

    /**
     * 从所有前置任务出发做 BFS，只要有任何路径回到 currentTaskId，就构成环。
     */
    private void detectCycle(Long groupId, Long currentTaskId, List<Long> preTaskIds) {
        Map<Long, TaskGroupRelation> relMap = lambdaQuery()
                .eq(TaskGroupRelation::getGroupId, groupId)
                .list()
                .stream()
                .collect(Collectors.toMap(TaskGroupRelation::getTaskId,
                        r -> r, (a, b) -> a));
        Set<Long> visited = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>(preTaskIds);

        while (!queue.isEmpty()) {
            Long cur = queue.poll();
            //任务依赖其本身
            if (cur.equals(currentTaskId)) {
                throw new BadDataException("当前任务组中存在任务循环依赖");
            }
            if (!visited.add(cur)) {
                //不包含当前任务直接跳过
                continue;
            }
            //深层次判断当前任务的Id是否产生了循环依赖
            TaskGroupRelation rel = relMap.get(cur);
            //因为这里在构建时就为已经查询过一次，rel绝对不为空，如果此时该任务的前置任务为空则跳过
            if (rel == null || StringUtils.isBlank(rel.getDependencyTaskId())) {
                continue;
            }
            //将该任务的前置依赖添加进队列的下一层次的循环依赖
            queue.addAll(getDependencyTaskIds(rel, cur));
        }
    }

    /**
     * 解析前置任务Id
     */
    private List<Long> getDependencyTaskIds(TaskGroupRelation relation,Long taskId) {
        String depStr = relation.getDependencyTaskId();
        if (StringUtils.isBlank(depStr)) {
            return CollUtils.emptyList();
        }
        List<Long> preTaskIds = Arrays.stream(depStr.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(Long::parseLong)
                .distinct()
                .toList();
        if (preTaskIds.isEmpty()) {
            return CollUtils.emptyList();
        }
        if (preTaskIds.contains(taskId)) {
            throw new BadDataException("任务不能依赖自身");
        }
        return preTaskIds;
    }

    /**
     * 检查任务是否可以放在一个任务组中执行
     */
    private void checkTaskInstanceUnify(List<TaskDefinition> taskDefinitions) {
        if (taskDefinitions.size() <= 1) {
            return;
        }

        String service = taskDefinitions.get(0).getService();
        for (TaskDefinition td : taskDefinitions) {
            //首次检测instanceConfig
            if (!Objects.equals(td.getService(), service)) {
                throw new BadDataException("任务的 service 不一致");
            }
        }

        Set<String> concreteConfigs = taskDefinitions.stream()
                .map(TaskDefinition::getInstanceConfig)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());

        if (concreteConfigs.size() > 1) {
            throw new BadDataException(
                    "任务的实例配置不一致：" + concreteConfigs);
        }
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
        String raw = taskGroupQueryDto.getDependencyTaskId();
        // 前置任务Id解析
        if (StringUtils.isNotBlank(raw)) {
            List<String> ids = Arrays.stream(raw.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .distinct()
                    .toList();
            if (ids.stream().anyMatch(s -> !s.matches("\\d+"))) {
                throw new BadRequestException("dependencyTaskId 格式错误");
            }
            if (!ids.isEmpty()) {
                lambdaQuery.and(w -> {
                    for (int i = 0; i < ids.size(); i++) {
                        if (i > 0) w.or();
                        w.apply("FIND_IN_SET({0}, dependency_task_id) > 0", ids.get(i));
                    }
                });
            }
        }
        lambdaQuery.eq(ObjectUtils.isNotEmpty(relationTaskId), TaskGroupRelation::getTaskId, relationTaskId);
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
