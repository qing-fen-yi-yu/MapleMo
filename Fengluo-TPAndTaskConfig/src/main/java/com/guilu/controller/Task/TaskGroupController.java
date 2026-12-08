package com.guilu.controller.Task;


import com.guilu.service.ITaskGroupRelationService;
import com.guilu.service.ITaskGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 任务组配置表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@RestController
@RequestMapping("/task/group")
@RequiredArgsConstructor
public class TaskGroupController {
    private final ITaskGroupRelationService groupRelationService;
    private final ITaskGroupService groupService;
}
