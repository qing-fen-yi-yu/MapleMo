package com.guilu.scanService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guilu.DynamicThreadPool.DynamicPool;
import com.guilu.DynamicThreadPool.DynamicPools;
import com.guilu.annotation.DynamicThreadPool;
import com.guilu.domain.po.*;
import com.guilu.enums.AlertSeverityType;
import com.guilu.enums.AlertStatus;
import com.guilu.enums.NotificationStatus;
import com.guilu.service.*;
import com.guilu.utils.AlertExpressionUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AlertNoticeService {
    private final IAlertRuleService alertRuleService;
    private final IAlertRuleChannelService alertRuleChannelService;
    private final IAlertChannelService alertChannelService;
    private final IAlertEventService alertEventService;
    private final IAlertNotificationService alertNotificationService;
    @DynamicThreadPool("告警通知消息发送线程池")
    private final DynamicPool alertNoticePool = DynamicPools.ioIntensivePool();

    // 获取当前正常的规则
    public Map<String,List<AlertRule>> getCurActiveRule() {
        // 拉取告警规则
        List<AlertRule> rules = alertRuleService.getCurActiveRule();
        if (rules == null || rules.isEmpty()) {
            return null;
        }
        //进行规则分批
        return rules.stream()
                .filter(rule -> rule != null && StringUtils.isNotBlank(rule.getMetricType()))
                .collect(Collectors.groupingBy(
                        rule -> rule.getMetricType().trim(),
                        LinkedHashMap::new,
                        Collectors.toList()));
    }
    public void evaluateRule(List<AlertRule> rules,List<MetricPoint> metricPoints){
        for (AlertRule rule : rules) {
            metricPoints.forEach(metricPoint -> {
                evaluateRule(rule,metricPoint);
            });
        }
    }
    // 进行指标与规则评估
    public void evaluateRule(AlertRule rule, MetricPoint point) {
        Optional<AlertExpressionUtils.EvaluationResult> evaluation =
                AlertExpressionUtils.evaluate(rule.getExpression(), point.value());
        if (evaluation.isEmpty() || !evaluation.get().matched()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        if (isMuted(rule, now)) {
            return;
        }

        AlertEvent lastEvent = findLatestWarningEvent(rule.getId(), point.service(), point.instance());
        int repeatInterval = rule.getRepeatIntervalSeconds() == null ? 1800 : rule.getRepeatIntervalSeconds();
        int maxRepeat = rule.getMaxRepeatCount() == null ? 0 : rule.getMaxRepeatCount();
        int nextCount = 1;
        if (lastEvent != null) {
            if (lastEvent.getFiredAt() != null
                    && Duration.between(lastEvent.getFiredAt(), now).getSeconds() < repeatInterval) {
                return;
            }
            nextCount = (lastEvent.getCount() == null ? 1 : lastEvent.getCount()) + 1;
            if (maxRepeat > 0 && nextCount > maxRepeat) {
                return;
            }
        }

        AlertEvent event = new AlertEvent()
                .setRuleId(rule.getId())
                .setServiceName(point.service())
                .setInstanceId(point.instance())
                .setMetricName(point.metric())
                .setLabelsJson(point.labelsJson())
                .setValue(point.value())
                .setThreshold(evaluation.get().threshold())
                .setSeverity(rule.getSeverity())
                .setStatus(AlertStatus.WARNING)
                .setFiredAt(now)
                .setCount(nextCount)
                .setCreatedAt(now);
        alertEventService.save(event);
        alertNoticePool.execute(()->notifyChannels(rule, event, point, now));
    }

    // 校验区间是否已经发送了告警若已发送成功则根据静默时间静默
    public AlertEvent findLatestWarningEvent(Long ruleId, String service, String instance) {
        LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<AlertEvent>()
                .eq(AlertEvent::getRuleId, ruleId)
                .eq(AlertEvent::getStatus, AlertStatus.WARNING);
        if (service == null) {
            wrapper.isNull(AlertEvent::getServiceName);
        } else {
            wrapper.eq(AlertEvent::getServiceName, service);
        }
        if (instance == null) {
            wrapper.isNull(AlertEvent::getInstanceId);
        } else {
            wrapper.eq(AlertEvent::getInstanceId, instance);
        }
        wrapper.orderByDesc(AlertEvent::getFiredAt).last("limit 1");
        return alertEventService.getOne(wrapper, false);
    }
    // 是否处于静音阶段
    public boolean isMuted(AlertRule rule, LocalDateTime now) {
        if (!Integer.valueOf(1).equals(rule.getMuteEnabled())
                || rule.getMuteStart() == null || rule.getMuteEnd() == null) {
            return false;
        }
        LocalTime current = now.toLocalTime();
        LocalTime start = rule.getMuteStart();
        LocalTime end = rule.getMuteEnd();
        if (start.equals(end)) {
            return false;
        }
        if (start.isBefore(end)) {
            return !current.isBefore(start) && current.isBefore(end);
        }
        return !current.isBefore(start) || current.isBefore(end);
    }
    // 发送告警通知
    public void notifyChannels(AlertRule rule, AlertEvent event, MetricPoint point, LocalDateTime now) {
        List<AlertRuleChannel> bindings = alertRuleChannelService.lambdaQuery()
                .eq(AlertRuleChannel::getRuleId, rule.getId())
                .eq(AlertRuleChannel::getEnabled, 1)
                .orderByAsc(AlertRuleChannel::getSort)
                .list();
        if (bindings == null || bindings.isEmpty()) {
            log.warn("告警规则未绑定可用通知渠道, ruleId={}", rule.getId());
            return;
        }
        String title = "## [" + rule.getRuleName()+severityName(rule) + "] " + rule.getRuleName();
        String content = buildContent(rule, point, event);

        for (AlertRuleChannel binding : bindings) {
            AlertChannel channel = alertChannelService.getById(binding.getChannelId());
            if (channel == null || !Integer.valueOf(1).equals(channel.getEnabled())) {
                continue;
            }
            boolean sent = false;
            String error = null;
            try {
                sent = alertChannelService.sendInfo(channel, title, content);
            } catch (Exception e) {
                error = e.getMessage();
                log.error("告警通知发送失败, eventId={}, channelId={}", event.getId(), channel.getId(), e);
            }
            AlertNotification notification = new AlertNotification()
                    .setEventId(event.getId())
                    .setChannelId(channel.getId())
                    .setChannelType(channel.getChannelType())
                    .setTitle(title)
                    .setContent(content)
                    .setStatus(sent ? NotificationStatus.SUCCESSFUL : NotificationStatus.FILED)
                    .setRetryCount(0)
                    .setMaxRetryCount(0)
                    .setSentAt(sent ? now : null)
                    .setErrorMessage(error)
                    .setCreatedAt(now)
                    .setUpdatedAt(now);
            alertNotificationService.save(notification);
        }
    }
    // 告警信息
    public String severityName(AlertRule rule) {
        AlertSeverityType severity = rule.getSeverity();
        if (severity == null){
            severity = AlertSeverityType.WARN;
        }
        return severity.getName().toUpperCase();
//        String color = "#eebe77";
//        switch (severity) {
//            case INFO -> color = "#eebe77";
//            case  WARN -> color = "#67C23A";
//            case ERROR -> color = "#F56C6C";
//        }
//        return String.format("<font color=%s>%s</font>",color,severity.getName().toUpperCase());
    }

    /**
     * 构建告警通知内容
     */
    public String buildContent(AlertRule rule, MetricPoint point, AlertEvent event) {
        StringBuilder builder = new StringBuilder();
        builder.append("告警规则：").append(rule.getRuleName()).append('\n');
        builder.append("指标：").append(point.metric()).append('\n');
        builder.append("当前值：").append(point.value())
                .append("，阈值：").append(event.getThreshold()).append('\n');
        builder.append("服务：").append(point.service() == null ? "-" : point.service())
                .append("，实例：").append(point.instance() == null ? "-" : point.instance()).append('\n');
        builder.append("时间：").append(event.getFiredAt()).append('\n');
        if (StringUtils.isNotBlank(rule.getDescription())) {
            builder.append("说明：").append(rule.getDescription());
        }
        return builder.toString();
    }

    public record MetricPoint(String metric, String service, String instance,
                               Double value, String labelsJson) {
    }
}
