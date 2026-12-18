package com.guilu.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.AlertNotificationQueryDto;
import com.guilu.domain.po.AlertNotification;
import com.guilu.service.IAlertNotificationService;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 告警通知发送记录表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/notification")
@RequiredArgsConstructor
public class AlertNotificationController {
    private final IAlertNotificationService alertNotificationService;
    @GetMapping("get/{id}")
    @ApiOperation("根据id获取")
    public Result<AlertNotification> getById(@PathVariable Long id){
        return Result.success(alertNotificationService.getById(id));
    }
    @ApiOperation("分页获取告警发送记录")
    @PostMapping("/page/query")
    public Result<Page<AlertNotification>> pageQuery(@RequestBody AlertNotificationQueryDto alertNotificationQueryDto){
        return Result.success(alertNotificationService.pageQuery(alertNotificationQueryDto));
    }
}
