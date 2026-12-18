package com.guilu.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.AlertGroupQueryDto;
import com.guilu.domain.po.AlertGroup;
import com.guilu.service.IAlertGroupService;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 告警分组 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/group")
@RequiredArgsConstructor
public class AlertGroupController {
    private final IAlertGroupService alertGroupService;
    @ApiOperation("添加规则组")
    @PostMapping("/add")
    public Result<Void> addGroup(@Valid @RequestBody AlertGroup alertGroup){
        alertGroupService.save(alertGroup);
        return Result.success();
    }
    @ApiOperation("禁用/启用规则组")
    @PutMapping("/enable/group/{id}")
    public Result<Void> enableGroup(@PathVariable Long id){
        alertGroupService.enableGroup(id);
        return Result.success();
    }
    @ApiOperation("更新规则组")
    @PutMapping("/update")
    public Result<Void> updateGroup(@RequestBody AlertGroup alertGroup){
        alertGroupService.updateById(alertGroup);
        return Result.success();
    }
    @ApiOperation("删除规则组，规则组全部移动到默认规则组中")
    @DeleteMapping("/delete/{id}")
    public Result<Void> deleteGroup(@PathVariable Long id){
        alertGroupService.removeGroup(id);
        return Result.success();
    }
    @ApiOperation("删除规则组，同时删除关联规则")
    @DeleteMapping("/delete/with/{id}")
    public Result<Void> deleteWithRule(@PathVariable Long id){
        alertGroupService.removeWithRule(id);
        return Result.success();
    }
    @ApiOperation("根据Id获取详情")
    @GetMapping("/get/{id}")
    public Result<AlertGroup> getGroupById(@PathVariable Long id){
        return Result.success(alertGroupService.getById(id));
    }
    @ApiOperation("分页获取")
    @PostMapping("/page/query")
    public Result<Page<AlertGroup>> pageQueryGroup(@RequestBody AlertGroupQueryDto alertGroupQueryDto){
        return Result.success(alertGroupService.pageQuery(alertGroupQueryDto));
    }
}
