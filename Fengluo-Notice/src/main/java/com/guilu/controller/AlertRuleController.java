package com.guilu.controller;


import com.guilu.service.IAlertRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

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
}
