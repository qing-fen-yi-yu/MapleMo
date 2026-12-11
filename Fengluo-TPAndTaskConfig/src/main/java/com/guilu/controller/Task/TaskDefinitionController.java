package com.guilu.controller.Task;


import com.guilu.domain.Result;
import com.guilu.domain.dto.TaskDto;
import com.guilu.domain.po.TaskDefinition;
import com.guilu.domain.vo.SpringScheduledTaskDfiVo;
import com.guilu.domain.vo.TaskExecutionVo;
import com.guilu.service.ITaskDefinitionService;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * <p>
 * 任务定义 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@RestController
@RequestMapping("/task/definition")
@RequiredArgsConstructor
public class TaskDefinitionController {
    private final ITaskDefinitionService taskDefinitionService;

    @PostMapping("/add")
    @ApiOperation("新增任务")
    public Result<Void> addTaskDefinition(@RequestBody TaskDefinition taskDefinition) {
        taskDefinitionService.addTaskDefinition(taskDefinition);
        return Result.success();
    }
    @GetMapping("/getById/{id}")
    @ApiOperation("根据Id获取任务详细信息")
    public Result<TaskDefinition> getTaskDefinition(@PathVariable String id){
        return Result.success(taskDefinitionService.getById(id));
    }
    @DeleteMapping("del/{id}")
    @ApiOperation("根据Id删除任务(同时删除任务组中的任务)")
    public Result<Void> deleteTaskDefinitionById(@PathVariable String id){
        taskDefinitionService.removeById(id);
        return Result.success();
    }
    @ApiOperation("根据任务Id执行任务-返回不同实例返回的结果")
    @PostMapping("run/task")
    public Result<List<TaskExecutionVo>> runTask(@Valid @RequestBody TaskDto taskDto,
                                                 @RequestParam(required = false,defaultValue = "false") Boolean test){
        return Result.success(taskDefinitionService.runTask(Long.parseLong(taskDto.getId()),
                taskDto.getInstanceConfig(),taskDto.getService(),test));
    }
    @ApiOperation("根据taskId取消任务")
    @PostMapping("cancel")
    public Result<Boolean> cancelTaskByName(@Valid @RequestBody TaskDto taskDto,@RequestParam Boolean isRemove){
        return Result.success(
                taskDefinitionService.cancelTaskByName(taskDto.getId(),isRemove,taskDto.getService(),
                        taskDto.getInstanceConfig()));
    }
    @ApiOperation("获取当前等待运行的任务")
    @PostMapping("/get/wait/task")
    public Result<List<String>> getWaitTask(@RequestParam String service,
                                            @RequestParam(required = false) String instanceConfig){
        return Result.success(taskDefinitionService.getWaitTask(service,instanceConfig));
    }
    @GetMapping("/get/scheduled/task")
    @ApiOperation("获取spring调度任务")
    public Result<List<SpringScheduledTaskDfiVo>> getScheduledScanTasks(@RequestParam String service,
                                                                        @RequestParam(required = false) String instanceConfig){
        return Result.success(taskDefinitionService.getScheduledScanTask(service,instanceConfig));
    }
}
