package com.guilu.service;

import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.po.TaskGroupRelation;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 任务组-任务关联表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
public interface ITaskGroupRelationService extends IService<TaskGroupRelation> {

    boolean validTaskRelation(TaskGroupRelation taskGroupRelation);

    void removeGroupId(Long groupId);

    Map<Long,List<TaskGroupRelation>> queryList(TaskGroupQueryDto taskGroupQueryDto, List<Long> groupId);
}
