package com.guilu.controller.Task;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.Result;
import com.guilu.domain.dto.TaskDto;
import com.guilu.domain.dto.query.TaskGroupQueryDto;
import com.guilu.domain.po.TaskGroup;
import com.guilu.domain.po.TaskGroupRelation;
import com.guilu.domain.query.QueryPage;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.domain.vo.TaskGroupDetailVO;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.service.ITaskGroupRelationService;
import com.guilu.service.ITaskGroupService;
import com.guilu.utils.BeanUtils;
import com.guilu.utils.CollUtils;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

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
    @PostMapping("/add/group")
    @ApiOperation("添加任务组")
    public Result<Void> addTaskGroup(@Valid @RequestBody TaskGroup taskGroup){
        groupService.save(taskGroup);
        return Result.success();
    }
    @PostMapping("/add/task/toGroup")
    @ApiOperation("关联任务组")
    public Result<Void> addTaskToGroup(@RequestBody TaskGroupRelation taskGroupRelation){
        if(groupRelationService.validTaskRelation(taskGroupRelation)){
            groupRelationService.save(taskGroupRelation);
        }
        return Result.success();
    }
    @PutMapping("/update/task/group")
    @ApiOperation("更新任务组信息")
    public Result<Void> updateTaskGroup(@RequestBody TaskGroup taskGroup){
        if (taskGroup.getId() == null) {
            throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
        }
        groupService.updateById(taskGroup);
        return Result.success();
    }
    @PutMapping("/update/task/relationById")
    @ApiOperation("更新组关联信息")
    public Result<Void> updateTaskRelation(@RequestBody TaskGroupRelation taskGroupRelation){
        if(taskGroupRelation.getId() == null) {
            throw new BadDataException(ResultInfo.Msg.REQUEST_PARAM_ILLEGAL);
        }
        if(groupRelationService.validTaskRelation(taskGroupRelation)) {
            groupRelationService.updateById(taskGroupRelation);
        }
        return Result.success();
    }
    @GetMapping("/get/detail/{groupId}")
    @ApiOperation("根据groupId获取详细信息")
    public Result<TaskGroupDetailVO> getGroupDetail(@PathVariable Long groupId){
        TaskGroup taskGroup = groupService.lambdaQuery()
                .eq(TaskGroup::getId, groupId).eq(TaskGroup::getDeleted, 0).one();
        List<TaskGroupRelation> relations = groupRelationService.lambdaQuery()
                .eq(TaskGroupRelation::getGroupId, groupId).list();
        TaskGroupDetailVO res = BeanUtils.toBean(taskGroup, TaskGroupDetailVO.class);
        res.setTaskRelations(relations);
        return Result.success(res);
    }
    @DeleteMapping("/delete/{groupId}")
    @ApiOperation("根据groupId删除")
    public Result<Void> deleteGroupById(@PathVariable Long groupId){
        groupService.removeById(groupId);
        return Result.success();
    }

    @PostMapping("page/query")
    @ApiOperation("分页查询")
    public Result<Page<TaskGroupDetailVO>> pageQuery(@RequestBody TaskGroupQueryDto taskGroupQueryDto){
        QueryPage page = taskGroupQueryDto.getPage();
        Page<TaskGroup> groupPage = groupService.page(new Page<>(page.getCurrent(),page.getPageSize()),
                groupService.createGroupQueryWrapper(taskGroupQueryDto));
        Page<TaskGroupDetailVO> res = new Page<>(groupPage.getCurrent(),groupPage.getSize(),groupPage.getTotal());
        if(res.getTotal() == 0L){
            return Result.success(res);
        }
        List<TaskGroup> records = groupPage.getRecords();
        //根据group查询对应关联信息
        List<TaskGroupDetailVO> taskGroupDetailVOS = BeanUtils.copyList(records, TaskGroupDetailVO.class);
        List<Long> groupId = taskGroupDetailVOS.stream().map(TaskGroupDetailVO::getId).toList();
        Map<Long,List<TaskGroupRelation>> relaMaps = groupRelationService.queryList(taskGroupQueryDto,groupId);
        if(CollUtils.isNotEmpty(relaMaps)){
            for (TaskGroupDetailVO taskGroupDetailVO : taskGroupDetailVOS) {
                taskGroupDetailVO.setTaskRelations(relaMaps.get(taskGroupDetailVO.getId()));
            }
        }

        res.setRecords(taskGroupDetailVOS);
        return Result.success(res);
    }

    @PostMapping("run/taskGroup")
    @ApiOperation("运行任务组-与原任务隔开")
    public Result<List<TaskExecutionVo>> runGroupTask(@Valid @RequestBody TaskDto taskDto,
                                                      @RequestParam(required = false,defaultValue = "false") Boolean test){
        Long groupId = Long.parseLong(taskDto.getId());
        String service = taskDto.getService();
        String instanceConfig = taskDto.getInstanceConfig();
        return Result.success(groupService.runTaskGroup(groupId,service,instanceConfig,test));
    }
    @PostMapping("cancel/group")
    @ApiOperation("取消任务组执行")
    public Result<Boolean> cancelGroup(@Valid @RequestBody TaskDto taskDto){
        Long groupId = Long.parseLong(taskDto.getId());
        String service = taskDto.getService();
        String instanceConfig = taskDto.getInstanceConfig();
        return Result.success(groupService.cancelTaskGroup(groupId,service,instanceConfig,false));
    }
}
