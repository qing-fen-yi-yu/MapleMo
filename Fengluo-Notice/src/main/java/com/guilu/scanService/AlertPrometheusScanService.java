package com.guilu.scanService;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.guilu.DynamicThreadPool.DynamicPool;
import com.guilu.DynamicThreadPool.DynamicPools;
import com.guilu.annotation.DynamicThreadPool;
import com.guilu.domain.po.AlertRule;
import com.guilu.utils.CollUtils;
import com.guilu.utils.JsonUtils;
import com.guilu.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Prometheus 扫描器
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "monitor.metrics.log.source",havingValue = "PROMETHEUS")
public class AlertPrometheusScanService {
    private final AlertNoticeService alertNoticeService;
    private final List<String> tarUrl; // prometheus地址
    @DynamicThreadPool("Prometheus查询线程池")
    private final DynamicPool prometheusQueryPool = DynamicPools.ioIntensivePool();

    private static final String RANGEQUERY = "api/v1/query_range";
    private static final String QUERY = "api/v1/query";
    public AlertPrometheusScanService(
            @Value("${monitor.metrics.prometheus.url:}") List<String> prometheusUrls,AlertNoticeService alertNoticeService) {
        this.alertNoticeService = alertNoticeService;
        // 对url进行过滤只保留校验通过的
        this.tarUrl = prometheusUrls == null ? CollUtils.emptyList() :
                prometheusUrls.stream()
                        .filter(this::validURL)
                        .toList();
    }

    /**
     * 扫描普罗米修斯指标
     */
    public void scan() {
        Map<String, List<AlertRule>> activeRule = alertNoticeService.getCurActiveRule();
        if(activeRule == null || activeRule.isEmpty()) return;
        String time = String.valueOf(Instant.now().getEpochSecond());
        String encode = URLEncoder.encode(time, StandardCharsets.UTF_8);
        String basicQuery = QUERY + "?query=up&time=" + encode;
        Collection<String> metricName = activeRule.keySet();
        List<CompletableFuture<List<AlertNoticeService.MetricPoint>>> futures = tarUrl.stream()
                .map(s -> CompletableFuture.supplyAsync(queryTask(s, basicQuery,metricName), prometheusQueryPool))
                .toList();
        // 以metric为key匹配,对结果按照指标进行构建表
        Map<String, List<AlertNoticeService.MetricPoint>> metricPointMap = futures.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(p -> p != null && StringUtils.isNotBlank(p.metric()))
                .collect(Collectors.groupingBy(
                        AlertNoticeService.MetricPoint::metric,
                        LinkedHashMap::new,
                        Collectors.toList()));
        metricPointMap.forEach((metricPoint, pointList) -> {
            List<AlertRule> alertRules = activeRule.get(metricPoint);
            alertNoticeService.evaluateRule(alertRules,pointList);
        });
    }
    // 构建普罗米修斯查询任务
    private Supplier<List<AlertNoticeService.MetricPoint>> queryTask(String tarUrl, String promQl,Collection<String> metricNames) {
        return () -> {
            try {
                String response = buildWebClient(tarUrl).get()
                        .uri(ub -> ub.path("/api/v1/query")
                                .queryParam("query", promQl)
                                .queryParam("time", Instant.now().getEpochSecond())
                                .build())
                        .retrieve()
                        .bodyToMono(String.class)
                        .timeout(Duration.ofSeconds(10))
                        .block();
                return structure(response,metricNames);
            } catch (Exception e) {
                log.warn("Prometheus query failed, url={}", tarUrl, e);
                return null;
            }
        };
    }
    // todo 解析prometheus返回的结果
    private List<AlertNoticeService.MetricPoint> structure(String queryResponse,Collection<String> metricNames){
        JSONObject jsonRes = JsonUtils.parseObj(queryResponse);
        if(jsonRes.get("status").equals("success")){
            // 解析dataJson
            JSONObject data = JsonUtils.parseObj(jsonRes.get("data"));
            JSONArray dataResult = JsonUtils.parseArray(data.get("result"));

        } else if(jsonRes.get("status").equals("error")){
            log.error("Prometheus 查询失败, The error:{}",jsonRes.get("error"));
        } else {
            log.error("prometheus 数据获取异常");
        }
        return null;
    }
    /**=================PROMETHEUS URL & WebClient=====================*/
    private boolean validURL(String url){
        if(StringUtils.isBlank(url)){
            return false;
        }
        url = url.contains("://") ? url : "http://" + url;
        return true;
    }
    private WebClient buildWebClient(String rawUri) {
        String withScheme = rawUri.contains("://") ? rawUri : "http://" + rawUri;
        URI uri;
        try {
            uri = URI.create(withScheme);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Invalid prometheus url: " + rawUri, e);
        }

        String scheme = uri.getScheme() == null ? "http" : uri.getScheme();
        String baseUrl = getBaseUrl(rawUri, uri, scheme);
        return WebClient.builder().baseUrl(baseUrl).build();
    }
    private String getBaseUrl(String rawUri, URI uri, String scheme) {
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalStateException("Prometheus url missing host: " + rawUri);
        }

        int port = uri.getPort() == -1 ? 9090 : uri.getPort();
        if (port < 1 || port > 65535) {
            throw new IllegalStateException("Invalid port in prometheus url: " + rawUri);
        }

        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        return scheme + "://" + host + ":" + port + path;
    }
}
