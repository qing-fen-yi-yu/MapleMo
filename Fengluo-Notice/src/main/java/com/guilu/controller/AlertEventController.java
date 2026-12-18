package com.guilu.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.AlertEventQueryDto;
import com.guilu.domain.po.AlertEvent;
import com.guilu.service.IAlertEventService;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 告警事件记录表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/event")
@RequiredArgsConstructor
public class AlertEventController {
    private final IAlertEventService alertEventService;
    @ApiOperation("根据ID查询告警事件")
    @GetMapping("get/{id}")
    public Result<AlertEvent> getAlertEventById(@PathVariable Long id){
        return Result.success(alertEventService.getById(id));
    }
    @ApiOperation("分页查询")
    @PostMapping("page/query")
    public Result<Page<AlertEvent>> pageQueryEvent(@RequestBody AlertEventQueryDto alertEventQueryDto){
        return Result.success(alertEventService.pageQueryEvent(alertEventQueryDto));
    }
}
