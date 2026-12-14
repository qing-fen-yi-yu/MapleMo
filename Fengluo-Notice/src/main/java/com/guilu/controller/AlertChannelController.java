package com.guilu.controller;


import com.guilu.domain.Result;
import com.guilu.domain.po.AlertChannel;
import com.guilu.enums.ChannelType;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.service.IAlertChannelService;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

import java.util.function.Function;

/**
 * <p>
 * 告警渠道配置表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/channel")
@RequiredArgsConstructor
public class AlertChannelController {
    private final IAlertChannelService alertChannelService;
    @PostMapping("/add")
    @ApiOperation("添加渠道配置")
    public Result<Void> addChannel(@Valid @RequestBody AlertChannel alertChannel){
        Function<AlertChannel, Boolean> valid = alertChannel.getChannelType().getValid();
        Boolean apply = valid.apply(alertChannel);
        if(apply){
            alertChannelService.save(alertChannel);
        } else {
            throw new BadDataException("配置错误");
        }
        return Result.success();
    }

}
