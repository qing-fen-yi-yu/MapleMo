package com.guilu.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.AlertChannelPageQueryDTO;
import com.guilu.domain.po.AlertChannel;
import com.guilu.enums.ChannelType;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.service.IAlertChannelService;
import com.guilu.utils.MailUtils;
import com.guilu.utils.ObjectUtils;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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
        ChannelType channelType = alertChannel.getChannelType();
        boolean validRes;
        if(channelType == ChannelType.MAIL){
            validRes = MailUtils.validMainConfig(alertChannel.getConfigJson());
        } else {
            validRes = channelType.getChannelConfigUtils().validChannelInfo(alertChannel);
        }
        if(validRes){
            alertChannelService.save(alertChannel);
        } else {
            throw new BadDataException("配置错误");
        }
        return Result.success();
    }
    @PostMapping("/test")
    @ApiOperation("测试渠道配置")
    public Result<String> test(@Valid @RequestBody AlertChannel alertChannel){
        alertChannelService.test(alertChannel);
        return Result.success();
    }
    @PostMapping("/testById/{channelId}")
    @ApiOperation("测试已添加的渠道配置")
    public Result<Void> testById(@PathVariable Long channelId){
        alertChannelService.testById(channelId);
        return Result.success();
    }

    @GetMapping("getById/{channelId}")
    @ApiOperation("根据Id获取渠道配置")
    public Result<AlertChannel> getById(@PathVariable Long channelId){
        return Result.success(alertChannelService.getById(channelId));
    }
    @PutMapping("/update")
    @ApiOperation("更修渠道配置")
    public Result<Void> updateChannelConfig(@RequestBody AlertChannel alertChannel){
        if(ObjectUtils.isEmpty(alertChannel.getId())){
            throw new BadDataException("更新渠道配置Id禁止为空");
        }
        alertChannelService.updateById(alertChannel);
        return Result.success();
    }
    @GetMapping("get/page")
    @ApiOperation("分页获取配置")
    public Result<Page<AlertChannel>> pageQueryChannel(@RequestBody AlertChannelPageQueryDTO alertChannelPageQueryDTO){
        return Result.success(alertChannelService.pageQueryChannel(alertChannelPageQueryDTO));
    }
}
