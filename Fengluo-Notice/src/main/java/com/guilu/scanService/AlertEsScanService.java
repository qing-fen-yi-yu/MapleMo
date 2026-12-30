package com.guilu.scanService;

import cn.hutool.core.convert.Convert;
import cn.hutool.json.JSONObject;
import com.guilu.client.Search.EsClient;
import com.guilu.constant.EsIndexConstants;
import com.guilu.constants.ResultInfo;
import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.domain.dto.Es.SearchQueryDto.CompoundBoolSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import com.guilu.domain.dto.Es.SearchQueryDto.SearchQuery;
import com.guilu.domain.po.AlertRule;
import com.guilu.dto.EsMapping.MetricsMapping;
import com.guilu.enums.EsQueryType;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 基于 ES 指标索引的告警扫描与通知
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertEsScanService {

    private final EsClient esClient;
    private final AlertNoticeService alertNoticeService;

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
        List<AlertRule> rules = alertNoticeService.getCurActiveRule();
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

        for (AlertNoticeService.MetricPoint point : parseLatestMetrics(hits)) {
            List<AlertRule> metricRules = rulesByMetric.get(point.metric());
            if (metricRules == null) {
                continue;
            }
            for (AlertRule rule : metricRules) {
                alertNoticeService.evaluateRule(rule, point);
            }
        }
    }

    // 构建Es 指标查询实体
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
    // 解析ES 取出的最新的指标
    private List<AlertNoticeService.MetricPoint> parseLatestMetrics(Map<String, String> hits) {
        List<AlertNoticeService.MetricPoint> points = new ArrayList<>();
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
                points.add(new AlertNoticeService.MetricPoint(metric, service, instance, value, normalizeLabels(labels)));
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
}
