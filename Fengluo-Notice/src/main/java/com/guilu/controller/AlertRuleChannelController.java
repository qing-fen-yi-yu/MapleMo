package com.guilu.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.AlertRuleChannelQueryDto;
import com.guilu.domain.po.AlertRuleChannel;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.service.IAlertChannelService;
import com.guilu.service.IAlertRuleChannelService;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 规则-渠道配置表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/rule/channel")
@RequiredArgsConstructor
public class AlertRuleChannelController {
    private final IAlertRuleChannelService ruleChannelService;
    @ApiOperation("添加配置")
    @PostMapping("add")
    public Result<Void> addRuleChannel(@Valid @RequestBody AlertRuleChannel alertRuleChannel){
        ruleChannelService.save(alertRuleChannel);
        return Result.success();
    }
    @ApiOperation("更新配置")
    @PutMapping("update")
    public Result<Void> updateRuleChannel(@RequestBody AlertRuleChannel alertRuleChannel){
        ruleChannelService.updateById(alertRuleChannel);
        return Result.success();
    }
    @GetMapping("/get/{id}")
    @ApiOperation("获取rule绑定信息")
    public Result<AlertRuleChannel> getRuleChannel(@PathVariable("id") Long id){
        return Result.success(ruleChannelService.getById(id));
    }
    @PostMapping("page/query")
    @ApiOperation("分页获取规则渠道绑定信息")
    public Result<Page<AlertRuleChannel>> pageQueryRuleChannel(@RequestBody AlertRuleChannelQueryDto alertRuleChannelQueryDto){
        return Result.success(ruleChannelService.pageQueryRuleChannel(alertRuleChannelQueryDto));
    }
    @PostMapping("test/channel/{id}")
    @ApiOperation("测试关联组")
    public Result<Void> testRuleChannel(@PathVariable Long id){
        ruleChannelService.testRuleChannel(id);
        return Result.success();
    }
}
