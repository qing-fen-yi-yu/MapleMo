package com.guilu.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilu.domain.Result;
import com.guilu.domain.dto.AlertRulePageQueryDto;
import com.guilu.domain.po.AlertRule;
import com.guilu.enums.AlertSeverityType;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.service.IAlertRuleService;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 告警规则表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/rule")
@RequiredArgsConstructor
public class AlertRuleController {
    private final IAlertRuleService ruleService;
    @ApiOperation("添加告警规则")
    @PostMapping("/add/rule")
    public Result<Void> addAlertRule(@Valid @RequestBody AlertRule alertRule) {
        ruleService.save(alertRule);
        return Result.success();
    }
    @ApiOperation("更新告警规则")
    @PutMapping("update/rule")
    public Result<Void> updateRule(@Valid @RequestBody AlertRule alertRule) {
        if(alertRule.getId() == null){
            throw new BadDataException("id禁止为空");
        }
        ruleService.updateById(alertRule);
        return Result.success();
    }
    @ApiOperation("获取规则")
    @GetMapping("get/by/{ruleId}")
    public Result<AlertRule> getRuleById(@PathVariable Long ruleId) {
        return Result.success(ruleService.getById(ruleId));
    }
    @ApiOperation("分页获取规则")
    @PostMapping("page/query")
    public Result<Page<AlertRule>> rulePageQuery(@RequestBody AlertRulePageQueryDto alertRulePageQueryDto){
        return Result.success(ruleService.pageQuery(alertRulePageQueryDto));
    }
}
