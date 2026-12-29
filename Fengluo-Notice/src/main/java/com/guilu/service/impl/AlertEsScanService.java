package com.guilu.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guilu.client.Search.EsClient;
import com.guilu.constant.EsIndexConstants;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.domain.dto.Es.SearchQueryDto.CompoundBoolSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import com.guilu.domain.dto.Es.SearchQueryDto.SearchQuery;
import com.guilu.domain.po.AlertChannel;
import com.guilu.domain.po.AlertEvent;
import com.guilu.domain.po.AlertNotification;
import com.guilu.domain.po.AlertRule;
import com.guilu.domain.po.AlertRuleChannel;
import com.guilu.dto.EsMapping.MetricsMapping;
import com.guilu.enums.AlertStatus;
import com.guilu.enums.EsQueryType;
import com.guilu.enums.NotificationStatus;
import com.guilu.instance.InstanceManager;
import com.guilu.service.IAlertChannelService;
import com.guilu.service.IAlertEventService;
import com.guilu.service.IAlertNotificationService;
import com.guilu.service.IAlertRuleChannelService;
import com.guilu.service.IAlertRuleService;
import com.guilu.utils.AlertExpressionUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 基于 ES 指标索引的告警扫描与通知。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertEsScanService {

    private final EsClient esClient;
    private final IAlertRuleService alertRuleService;
    private final IAlertRuleChannelService alertRuleChannelService;
    private final IAlertChannelService alertChannelService;
    private final IAlertEventService alertEventService;
    private final IAlertNotificationService alertNotificationService;
    private final InstanceManager instanceManager;

    @Value("${monitor.metrics.es.scan-window-seconds:60}")
    private long scanWindowSeconds;
    @Value("${monitor.metrics.es.scan-size:1000}")
    private int scanSize;

    /**
     * 确保指标索引存在
     */
    public boolean ensureMetricsIndex() {
        try {
            Result<Void> create = esClient.createIndex(IndexProperties.from(MetricsMapping.class));
            if (create == null || create.getCode() != ResultInfo.Code.SUCCESS) {
                log.error("ES:指标索引库创建失败, code={}, message={}",
                        create == null ? null : create.getCode(),
                        create == null ? null : create.getMessage());
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("ES:指标索引库初始化异常", e);
            return false;
        }
    }

    /**
     * 拉取最近时间窗口内的指标并匹配告警规则。
     */
    public void scan() {
        // 拉取告警规则
        List<AlertRule> rules = alertRuleService.getCurActiveRule();
        if (rules == null || rules.isEmpty()) {
            return;
        }
        //进行规则分批
        Map<String, List<AlertRule>> rulesByMetric = rules.stream()
                .filter(rule -> rule != null && StringUtils.isNotBlank(rule.getMetricType()))
                .collect(Collectors.groupingBy(
                        rule -> rule.getMetricType().trim(),
                        LinkedHashMap::new,
                        Collectors.toList()));
        if (rulesByMetric.isEmpty()) {
            return;
        }
        Result<Map<String, String>> response = esClient.simpleSearch(buildSearchDto(rulesByMetric.keySet()));
        if(response == null || response.getCode() != ResultInfo.Code.SUCCESS) {
            return;
        }
        Map<String, String> hits = response.getData();
        if (hits == null || hits.isEmpty()) {
            return;
        }

        for (MetricPoint point : parseLatestMetrics(hits)) {
            List<AlertRule> metricRules = rulesByMetric.get(point.metric());
            if (metricRules == null) {
                continue;
            }
            for (AlertRule rule : metricRules) {
                evaluateRule(rule, point);
            }
        }
    }

    private EsSearchDto buildSearchDto(Collection<String> metricNames) {
        SearchQuery.ExactMatch.Terms metricFilter = SearchQuery.ExactMatch.Terms.builder()
                .field("metric")
                .values(metricNames)
                .queryType(EsQueryType.EXACT)
                .build();
        SearchQuery.ExactMatch.Range timeRange = SearchQuery.ExactMatch.Range.builder()
                .field("@timestamp")
                .gte("now-" + scanWindowSeconds + "s")
                .queryType(EsQueryType.EXACT)
                .build();
        CompoundBoolSearchQuery query = CompoundBoolSearchQuery.builder()
                .queryType(EsQueryType.BOOLQUERY)
                .filter(List.of(metricFilter, timeRange))
                .build();
        return EsSearchDto.builder()
                .index(EsIndexConstants.MONITORMETRICS)
                .current(1)
                .pageSize(scanSize)
                .query(query)
                .resHandle(SearchQuery.ResHandle.builder()
                        .sorts(List.of(new SearchQuery.ResHandle.Sort("@timestamp", "desc")))
                        .build())
                .build();
    }

    private List<MetricPoint> parseLatestMetrics(Map<String, String> hits) {
        List<MetricPoint> points = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String json : hits.values()) {
            if (StringUtils.isBlank(json)) {
                continue;
            }
            try {
                JSONObject object = JsonUtils.parseObj(json);
                String metric = object.getStr("metric");
                Object valueObj = object.get("value");
                Double value = Convert.toDouble(valueObj, null);
                if (StringUtils.isBlank(metric) || value == null) {
                    continue;
                }
                String service = object.getStr("service");
                String instance = object.getStr("instance");
                // 结果按 @timestamp 倒序，同一实例只取最新一条
                String key = metric + "|" + (service == null ? "" : service) + "|" + (instance == null ? "" : instance);
                if (!seen.add(key)) {
                    continue;
                }
                Object labels = object.get("labels");
                points.add(new MetricPoint(metric, service, instance, value, normalizeLabels(labels)));
            } catch (Exception e) {
                log.warn("ES:解析指标文档失败: {}", e.getMessage());
            }
        }
        return points;
    }

    private String normalizeLabels(Object labels) {
        if (labels == null) {
            return null;
        }
        try {
            return JsonUtils.parse(labels).toJSONString(0);
        } catch (Exception e) {
            return String.valueOf(labels);
        }
    }

    private void evaluateRule(AlertRule rule, MetricPoint point) {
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
        notifyChannels(rule, event, point, now);
    }

    private AlertEvent findLatestWarningEvent(Long ruleId, String service, String instance) {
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

    private boolean isMuted(AlertRule rule, LocalDateTime now) {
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

    private void notifyChannels(AlertRule rule, AlertEvent event, MetricPoint point, LocalDateTime now) {
        List<AlertRuleChannel> bindings = alertRuleChannelService.lambdaQuery()
                .eq(AlertRuleChannel::getRuleId, rule.getId())
                .eq(AlertRuleChannel::getEnabled, 1)
                .orderByAsc(AlertRuleChannel::getSort)
                .list();
        if (bindings == null || bindings.isEmpty()) {
            log.warn("告警规则未绑定可用通知渠道, ruleId={}", rule.getId());
            return;
        }
        String title = "[" + severityName(rule) + "] " + rule.getRuleName();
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

    private String severityName(AlertRule rule) {
        return rule.getSeverity() == null ? "WARN" : rule.getSeverity().getName().toUpperCase();
    }

    private String buildContent(AlertRule rule, MetricPoint point, AlertEvent event) {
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

    private record MetricPoint(String metric, String service, String instance,
                               Double value, String labelsJson) {
    }
}
