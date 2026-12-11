package com.guilu.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.po.TaskGroup;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guilu.domain.vo.TaskExecutionVo;

import java.util.List;

/**
 * <p>
 * 任务组配置表 服务类
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
public interface ITaskGroupService extends IService<TaskGroup> {

    Wrapper<TaskGroup> createGroupQueryWrapper(TaskGroupQueryDto taskGroupQueryDto);

    List<TaskExecutionVo> runTaskGroup(Long groupId, String service, String instanceConfig,Boolean test);

    Boolean cancelTaskGroup(Long groupId, String service, String instanceConfig,Boolean isRemove);
}
