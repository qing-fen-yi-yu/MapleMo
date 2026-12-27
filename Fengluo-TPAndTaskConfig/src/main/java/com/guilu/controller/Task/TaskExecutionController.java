package com.guilu.controller.Task;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.query.TaskExecutionQueryDto;
import com.guilu.domain.po.Task.TaskExecutionLogRecord;
import com.guilu.domain.po.TaskExecution;
import com.guilu.serverClient.client.TaskClient;
import com.guilu.service.ITaskExecutionService;
import com.guilu.utils.BeanUtils;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import static com.guilu.Constants.ClientConstant.Task.RECORDTASK;

/**
 * <p>
 * 任务执行记录 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-10-12
 */
@RestController
@RequestMapping("/task/execution")
@RequiredArgsConstructor
public class TaskExecutionController {
    private final TaskClient taskClient;
    private final ITaskExecutionService taskExecutionService;
    @GetMapping("getRecentlyRecord")
    @ApiOperation("获取最近的5分钟内的任务执行记录")
    public Result<List<TaskExecution>> getRecentlyRecord(@RequestParam String service,@RequestParam(required = false) String instanceConfig){
        return Result.success(taskExecutionService.getRecentTaskExecRecord(taskClient.getRecord(service,instanceConfig)));
    }
    @GetMapping("/getRecordBy/{id}")
    @ApiOperation("根据id获取任务执行信息")
    public Result<TaskExecution> getRecordBy(@PathVariable String id){
        return Result.success(taskExecutionService.getById(id));
    }
    @PostMapping("getRecord/page")
    @ApiOperation("分页获取运行时间以上的任务")
    public Result<Page<TaskExecution>> pageQueryTaskExecution(@RequestBody TaskExecutionQueryDto queryDto){
        return Result.success(taskExecutionService.pageQueryExecution(queryDto));
    }

    @PostMapping("json/supple")
    @ApiOperation("上传json文件并进行解析补录执行记录")
    public Result<Integer> suppleByJsonFile(@RequestParam("file")MultipartFile file){
        if (file.isEmpty()) {
            return Result.error("文件为空!");
        }
        String originalFilename = file.getOriginalFilename();
        if(originalFilename != null && !originalFilename.toLowerCase().endsWith(".json")){
            return Result.error("文件必须为json文件");
        }
        return Result.success(taskExecutionService.suppleByJsonFile(file));
    }
    @PostMapping(RECORDTASK)
    @ApiOperation("非公开接口-接收写入数据至数据库")
    public Boolean addRecord(@RequestBody List<TaskExecutionLogRecord> records) {
        List<TaskExecution> entities = records.stream()
                .map(record -> {
                    TaskExecution entity = new TaskExecution();
                    BeanUtils.copyProperties(record.getTaskExecution(), entity);
                    return entity;
                }).toList();
        return taskExecutionService.saveRecord(entities);
    }
}
